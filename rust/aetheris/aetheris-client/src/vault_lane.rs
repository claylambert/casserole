//! The vault thread. It owns the Tokio runtime and the open files.
//! The paint thread posts a job and returns. A note carries the rows back.

use std::collections::HashMap;
use std::path::PathBuf;
use std::sync::mpsc::{self, Receiver, RecvTimeoutError, Sender};
use std::thread;
use std::time::{Duration, Instant};

use crate::graph::model::GraphModel;
use crate::vault::{CanvasRow, CellRow, Vault};

/// One posted vault job. The epoch on the note drops a stale result.
pub(crate) enum VaultJob {
    Open {
        epoch: u64,
        user: String,
        path: PathBuf,
    },
    Touch {
        user: String,
        path: PathBuf,
    },
    Pour {
        epoch: u64,
        user: String,
        canvas: String,
    },
    SaveGraph {
        epoch: u64,
        user: String,
        canvas: String,
        model: GraphModel,
        layout: String,
        seats: Vec<(String, i32, i32)>,
    },
    Sync {
        epoch: u64,
        user: String,
        canvas: String,
        cells: Vec<CellRow>,
        hold: Vec<String>,
        stamp: u64,
    },
    Search {
        epoch: u64,
        user: String,
        canvas: String,
        needle: String,
    },
    Clear {
        epoch: u64,
        user: String,
        canvas: String,
    },
    Shutdown,
}

/// One result the paint thread applies.
#[derive(Debug)]
pub(crate) enum VaultNote {
    Opened {
        epoch: u64,
        user: String,
        canvas: CanvasRow,
    },
    OpenEmpty {
        epoch: u64,
        user: String,
    },
    Poured {
        epoch: u64,
        canvas: String,
        model: GraphModel,
        seats: Vec<(String, String, i32, i32)>,
    },
    GraphSaved {
        epoch: u64,
        canvas: String,
        ok: bool,
    },
    Recalled {
        epoch: u64,
        canvas: String,
        model: GraphModel,
        seats: Vec<(String, String, i32, i32)>,
    },
    Synced {
        epoch: u64,
        stamp: u64,
        ok: bool,
    },
    Searched {
        epoch: u64,
        hits: Result<Vec<String>, ()>,
    },
    Cleared {
        epoch: u64,
        canvas: String,
        ok: bool,
    },
}

pub(crate) struct VaultLane {
    pub jobs: Sender<VaultJob>,
    pub notes: Receiver<VaultNote>,
    pub done: Receiver<()>,
}

/// The worker thread creates its own current-thread runtime.
pub(crate) fn spawn() -> VaultLane {
    let (jobs_tx, jobs_rx) = mpsc::channel();
    let (notes_tx, notes_rx) = mpsc::channel();
    let (done_tx, done_rx) = mpsc::channel();
    let _ = thread::Builder::new()
        .name("aetheris-vault".to_string())
        .spawn(move || worker(jobs_rx, notes_tx, done_tx));
    VaultLane {
        jobs: jobs_tx,
        notes: notes_rx,
        done: done_rx,
    }
}

#[derive(Clone)]
enum Retry {
    Open {
        epoch: u64,
        user: String,
        path: PathBuf,
        delay_ms: u64,
        at: Instant,
    },
    Pour {
        epoch: u64,
        user: String,
        canvas: String,
        delay_ms: u64,
        at: Instant,
    },
    Touch {
        user: String,
        path: PathBuf,
        delay_ms: u64,
        at: Instant,
    },
}

impl Retry {
    fn at(&self) -> Instant {
        match self {
            Self::Open { at, .. } | Self::Pour { at, .. } | Self::Touch { at, .. } => *at,
        }
    }

    fn next(self) -> VaultJob {
        match self {
            Self::Open { epoch, user, path, .. } => VaultJob::Open { epoch, user, path },
            Self::Pour { epoch, user, canvas, .. } => VaultJob::Pour { epoch, user, canvas },
            Self::Touch { user, path, .. } => VaultJob::Touch { user, path },
        }
    }
}

fn worker(rx: Receiver<VaultJob>, notes: Sender<VaultNote>, done: Sender<()>) {
    let rt = match tokio::runtime::Builder::new_current_thread()
        .enable_all()
        .build()
    {
        Ok(rt) => rt,
        Err(_) => {
            let _ = done.send(());
            return;
        }
    };
    let mut open: HashMap<String, Vault> = HashMap::new();
    let mut retry: Option<Retry> = None;
    loop {
        let job = next_job(&rx, &mut retry);
        let Some(job) = job else {
            break;
        };
        match job {
            VaultJob::Shutdown => {
                open.clear();
                let _ = done.send(());
                break;
            }
            VaultJob::Open { epoch, user, path } => {
                let prior = open_delay(&retry);
                retry = None;
                match rt.block_on(Vault::open(&path, &user)) {
                    Ok(vault) => match rt.block_on(vault.load_or_create()) {
                        Ok(canvases) => {
                            let canvas = canvases.into_iter().next();
                            open.insert(user.clone(), vault);
                            if let Some(canvas) = canvas {
                                let _ = notes.send(VaultNote::Opened { epoch, user, canvas });
                            } else {
                                let _ = notes.send(VaultNote::OpenEmpty { epoch, user });
                            }
                        }
                        Err(_) => retry = Some(arm_open(prior, epoch, user, path)),
                    },
                    Err(_) => retry = Some(arm_open(prior, epoch, user, path)),
                }
            }
            VaultJob::Touch { user, path } => {
                if open.contains_key(&user) {
                    retry = None;
                    continue;
                }
                let prior = touch_delay(&retry);
                retry = None;
                match rt.block_on(Vault::open(&path, &user)) {
                    Ok(vault) => {
                        open.insert(user, vault);
                    }
                    Err(_) => retry = Some(arm_touch(prior, user, path)),
                }
            }
            VaultJob::Pour { epoch, user, canvas } => {
                let prior = pour_delay(&retry);
                match open.get(&user) {
                    Some(vault) => match rt.block_on(vault.load_graph(&canvas)) {
                        Ok((model, seats)) => {
                            retry = None;
                            let _ = notes.send(VaultNote::Poured {
                                epoch,
                                canvas,
                                model,
                                seats,
                            });
                        }
                        Err(_) => {
                            if !matches!(retry, Some(Retry::Open { .. } | Retry::Touch { .. })) {
                                retry = Some(arm_pour(prior, epoch, user, canvas));
                            }
                        }
                    },
                    None => {}
                }
            }
            VaultJob::SaveGraph {
                epoch,
                user,
                canvas,
                model,
                layout,
                seats,
            } => {
                let Some(vault) = open.get(&user) else {
                    let _ = notes.send(VaultNote::GraphSaved {
                        epoch,
                        canvas,
                        ok: false,
                    });
                    continue;
                };
                match rt.block_on(vault.save_graph(&canvas, &model, &layout, &seats)) {
                    Ok(()) => {
                        let _ = notes.send(VaultNote::GraphSaved {
                            epoch,
                            canvas,
                            ok: true,
                        });
                    }
                    Err(_) => match rt.block_on(vault.load_graph(&canvas)) {
                        Ok((model, seats)) => {
                            let _ = notes.send(VaultNote::Recalled {
                                epoch,
                                canvas,
                                model,
                                seats,
                            });
                        }
                        Err(_) => {
                            let _ = notes.send(VaultNote::GraphSaved {
                                epoch,
                                canvas,
                                ok: false,
                            });
                        }
                    },
                }
            }
            VaultJob::Sync {
                epoch,
                user,
                canvas,
                cells,
                hold,
                stamp,
            } => {
                let ok = match open.get(&user) {
                    Some(vault) => rt.block_on(vault.sync_deck(&canvas, &cells, &hold)).is_ok(),
                    None => false,
                };
                let _ = notes.send(VaultNote::Synced { epoch, stamp, ok });
            }
            VaultJob::Search {
                epoch,
                user,
                canvas,
                needle,
            } => {
                let hits = match open.get(&user) {
                    Some(vault) => match rt.block_on(vault.search(&canvas, &needle)) {
                        Ok(hits) => Ok(hits),
                        Err(_) => Err(()),
                    },
                    None => Err(()),
                };
                let _ = notes.send(VaultNote::Searched { epoch, hits });
            }
            VaultJob::Clear { epoch, user, canvas } => {
                let ok = match open.get(&user) {
                    Some(vault) => rt.block_on(vault.clear_graph(&canvas)).is_ok(),
                    None => false,
                };
                let _ = notes.send(VaultNote::Cleared { epoch, canvas, ok });
            }
        }
    }
}

fn arm_delay(prior: Option<u64>) -> (u64, Instant) {
    let delay = prior.map(|ms| (ms * 2).min(500)).unwrap_or(40);
    (delay, Instant::now() + Duration::from_millis(delay))
}

fn arm_open(prior: Option<u64>, epoch: u64, user: String, path: PathBuf) -> Retry {
    let (delay_ms, at) = arm_delay(prior);
    Retry::Open {
        epoch,
        user,
        path,
        delay_ms,
        at,
    }
}

fn arm_pour(prior: Option<u64>, epoch: u64, user: String, canvas: String) -> Retry {
    let (delay_ms, at) = arm_delay(prior);
    Retry::Pour {
        epoch,
        user,
        canvas,
        delay_ms,
        at,
    }
}

fn arm_touch(prior: Option<u64>, user: String, path: PathBuf) -> Retry {
    let (delay_ms, at) = arm_delay(prior);
    Retry::Touch {
        user,
        path,
        delay_ms,
        at,
    }
}

fn open_delay(retry: &Option<Retry>) -> Option<u64> {
    match retry {
        Some(Retry::Open { delay_ms, .. }) => Some(*delay_ms),
        _ => None,
    }
}

fn pour_delay(retry: &Option<Retry>) -> Option<u64> {
    match retry {
        Some(Retry::Pour { delay_ms, .. }) => Some(*delay_ms),
        _ => None,
    }
}

fn touch_delay(retry: &Option<Retry>) -> Option<u64> {
    match retry {
        Some(Retry::Touch { delay_ms, .. }) => Some(*delay_ms),
        _ => None,
    }
}

fn next_job(rx: &Receiver<VaultJob>, retry: &mut Option<Retry>) -> Option<VaultJob> {
    let Some(pending) = retry.clone() else {
        return match rx.recv() {
            Ok(job) => Some(job),
            Err(_) => None,
        };
    };
    let wait = pending.at().saturating_duration_since(Instant::now());
    if wait.is_zero() {
        *retry = None;
        return Some(pending.next());
    }
    match rx.recv_timeout(wait) {
        Ok(job) => Some(job),
        Err(RecvTimeoutError::Timeout) => {
            *retry = None;
            Some(pending.next())
        }
        Err(RecvTimeoutError::Disconnected) => None,
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn a_posted_open_lands_on_the_worker() {
        let lane = spawn();
        lane.jobs
            .send(VaultJob::Open {
                epoch: 1,
                user: "ada".to_string(),
                path: PathBuf::from(":memory:"),
            })
            .unwrap();
        let note = lane.notes.recv_timeout(Duration::from_secs(8)).unwrap();
        match note {
            VaultNote::Opened { user, canvas, .. } => {
                assert_eq!(user, "ada");
                assert!(!canvas.id.is_empty());
                assert!(!canvas.cells.is_empty());
            }
            other => panic!("open note {other:?}"),
        }
        lane.jobs.send(VaultJob::Shutdown).unwrap();
        let _ = lane.done.recv_timeout(Duration::from_secs(2));
    }
}
