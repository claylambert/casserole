//! The connect thread. It writes the door and starts the session.
//! The paint thread posts a job and returns. A note carries the session back.

use std::path::PathBuf;
use std::sync::mpsc::{self, Receiver, Sender};
use std::thread;

use crate::door::Door;
use crate::session::Session;

/// One posted connect job. The epoch on the note drops a stale result.
pub(crate) enum ConnectJob {
    Start {
        epoch: u64,
        path: Option<PathBuf>,
        host: String,
        port: u16,
        user: String,
        password: String,
        remember: bool,
        term: String,
    },
    /// The probe names the worker thread. It does not start a session.
    #[cfg(test)]
    Probe {
        epoch: u64,
    },
    Shutdown,
}

/// One result the paint thread applies.
pub(crate) enum ConnectNote {
    Up {
        epoch: u64,
        session: Session,
    },
    Down {
        epoch: u64,
        text: String,
    },
}

pub(crate) struct ConnectLane {
    pub jobs: Sender<ConnectJob>,
    pub notes: Receiver<ConnectNote>,
    pub done: Receiver<()>,
}

/// The worker thread is named `aetheris-connect`.
pub(crate) fn spawn() -> ConnectLane {
    let (jobs_tx, jobs_rx) = mpsc::channel();
    let (notes_tx, notes_rx) = mpsc::channel();
    let (done_tx, done_rx) = mpsc::channel();
    let _ = thread::Builder::new()
        .name("aetheris-connect".to_string())
        .spawn(move || worker(jobs_rx, notes_tx, done_tx));
    ConnectLane {
        jobs: jobs_tx,
        notes: notes_rx,
        done: done_rx,
    }
}

/// The paint thread posts when this is true. A test thread keeps the synchronous path.
pub(crate) fn connect_leaves_the_ui(on_ui: bool) -> bool {
    on_ui
}

/// A note lands only when its epoch is the click that is still current.
pub(crate) fn note_is_current(note_epoch: u64, live_epoch: u64) -> bool {
    note_epoch == live_epoch
}

fn worker(rx: Receiver<ConnectJob>, notes: Sender<ConnectNote>, done: Sender<()>) {
    loop {
        let job = match rx.recv() {
            Ok(job) => job,
            Err(_) => break,
        };
        match job {
            ConnectJob::Shutdown => {
                let _ = done.send(());
                break;
            }
            ConnectJob::Start {
                epoch,
                path,
                host,
                port,
                user,
                password,
                remember,
                term,
            } => {
                if let Some(path) = path {
                    let legacy = path.with_file_name(".ssh-client.properties");
                    if let Ok(mut door) = Door::open(&path, &legacy) {
                        door.set_host(host.clone());
                        door.set_username(user.clone());
                        door.set_password(password.clone());
                        door.set_remember(remember);
                        door.set_port(port);
                        let _ = door.save();
                    }
                }
                match Session::start(host, port, user, password, term) {
                    Ok(session) => {
                        let _ = notes.send(ConnectNote::Up { epoch, session });
                    }
                    Err(text) => {
                        let _ = notes.send(ConnectNote::Down {
                            epoch,
                            text: text.to_string(),
                        });
                    }
                }
            }
            #[cfg(test)]
            ConnectJob::Probe { epoch } => {
                let text = thread::current().name().unwrap_or("").to_string();
                let _ = notes.send(ConnectNote::Down { epoch, text });
            }
        }
    }
}

#[cfg(test)]
mod tests {
    use super::{connect_leaves_the_ui, note_is_current, spawn, ConnectJob, ConnectNote};
    use std::time::{Duration, Instant};

    #[test]
    fn the_ui_lane_posts_connect() {
        assert!(connect_leaves_the_ui(true));
        assert!(!connect_leaves_the_ui(false));
        assert!(note_is_current(3, 3));
        assert!(!note_is_current(2, 3));
    }

    #[test]
    fn a_posted_connect_leaves_the_caller() {
        let lane = spawn();
        let began = Instant::now();
        lane.jobs.send(ConnectJob::Probe { epoch: 7 }).unwrap();
        assert!(began.elapsed() < Duration::from_millis(250));
        let note = lane
            .notes
            .recv_timeout(Duration::from_secs(2))
            .expect("probe note");
        match note {
            ConnectNote::Down { epoch, text } => {
                assert_eq!(epoch, 7);
                assert_eq!(text, "aetheris-connect");
            }
            ConnectNote::Up { .. } => panic!("probe started a session"),
        }
        lane.jobs.send(ConnectJob::Shutdown).unwrap();
        assert!(lane.done.recv_timeout(Duration::from_secs(2)).is_ok());
        assert!(lane.notes.try_recv().is_err());
    }
}
