# Module vault_lane

[Rust tree](../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/vault_lane.rs`

The vault thread. It owns the Tokio runtime and the open files.
The paint thread posts a job and returns. A note carries the rows back.

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| enum | [`VaultJob`](vault_lane/enum.VaultJob.md) | One posted vault job. The epoch on the note drops a stale result. |
| enum | [`VaultNote`](vault_lane/enum.VaultNote.md) | One result the paint thread applies. |
| struct | [`VaultLane`](vault_lane/struct.VaultLane.md) |  |
| enum | [`Retry`](vault_lane/enum.Retry.md) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`spawn`](#function-spawn) | The `spawn` function starts the vault worker and returns its lane. |
| fn | [`worker`](#function-worker) | The `worker` function owns the open vaults and runs each job on its runtime. |
| fn | [`arm_delay`](#function-arm_delay) | The `arm_delay` function returns the next wait and the instant that wait ends. |
| fn | [`arm_open`](#function-arm_open) | The `arm_open` function builds an open retry from `prior`. |
| fn | [`arm_pour`](#function-arm_pour) | The `arm_pour` function builds a pour retry from `prior`. |
| fn | [`arm_touch`](#function-arm_touch) | The `arm_touch` function builds a touch retry from `prior`. |
| fn | [`open_delay`](#function-open_delay) | The `open_delay` function returns the wait stored on an open retry. |
| fn | [`pour_delay`](#function-pour_delay) | The `pour_delay` function returns the wait stored on a pour retry. |
| fn | [`touch_delay`](#function-touch_delay) | The `touch_delay` function returns the wait stored on a touch retry. |
| fn | [`next_job`](#function-next_job) | The `next_job` function returns the next job, or nothing when `rx` is closed. |

## Function Detail

### spawn

<a id="function-spawn"></a>

```rust
pub(crate) fn spawn() -> VaultLane
```

The `spawn` function starts the vault worker and returns its lane.
It opens a job channel, a note channel, and a done channel. It spawns a thread named `aetheris-vault` that runs `worker`. The worker thread creates its own current-thread runtime. A spawn failure is ignored.
The caller does not open a file. It returns a `VaultLane` holding the job sender, the note receiver, and the done receiver.

### worker

<a id="function-worker"></a>

```rust
fn worker(rx: Receiver<VaultJob>, notes: Sender<VaultNote>, done: Sender<()>)
```

The `worker` function owns the open vaults and runs each job on its runtime.
It builds a current-thread runtime with every driver enabled. A failed build sends `done` and returns. The open map starts empty and the retry starts empty. `next_job` waits for `rx` or for a due retry. A closed channel ends the loop. `Shutdown` clears the open map, sends `done`, and breaks. `Open` clears the retry, opens `path` for `user`, and loads or creates canvases. The first canvas sends `Opened`. Later canvases are not sent. No canvas sends `OpenEmpty`. A failed open or load arms an open retry. `Touch` of a user already open clears the retry and waits for the next job. Any other touch opens `path` and stores the vault, or arms a touch retry. `Pour` of an open user loads the graph. Success clears the retry and sends `Poured`. A failed load arms a pour retry unless an open or touch retry is already waiting. A pour for a user that is not open leaves the retry and sends nothing. `SaveGraph` for a missing user sends `GraphSaved` with ok false. A successful save sends `GraphSaved` with ok true. A failed save reloads the graph and sends `Recalled`, or sends `GraphSaved` with ok false when the reload also fails. `Sync` calls `sync_deck` when the user is open and sends `Synced` with `stamp` and that result. `Search` sends `Searched` with the hits, or with an error when the user is missing or the search fails. `Clear` sends `Cleared` with the result of `clear_graph`, or with ok false when the user is missing.
It does not run on the paint thread. It returns nothing.

### arm_delay

<a id="function-arm_delay"></a>

```rust
fn arm_delay(prior: Option<u64>) -> (u64, Instant)
```

The `arm_delay` function returns the next wait and the instant that wait ends.
A missing `prior` waits 40 milliseconds. A stored `prior` waits twice that many milliseconds, and not more than 500. The instant is now plus that wait.
It does not sleep. It returns the millisecond count and that instant.

### arm_open

<a id="function-arm_open"></a>

```rust
fn arm_open(prior: Option<u64>, epoch: u64, user: String, path: PathBuf) -> Retry
```

The `arm_open` function builds an open retry from `prior`.
`arm_delay` chooses the wait. The retry keeps `epoch`, `user`, `path`, that wait, and the instant.
It does not open `path`. It returns the retry.

### arm_pour

<a id="function-arm_pour"></a>

```rust
fn arm_pour(
    prior: Option<u64>,
    epoch: u64,
    generation: u64,
    user: String,
    canvas: String,
) -> Retry
```

The `arm_pour` function builds a pour retry from `prior`.
`arm_delay` chooses the wait. The retry keeps `epoch`, `generation`, `user`, `canvas`, that wait, and the instant.
It does not load the graph. It returns the retry.

### arm_touch

<a id="function-arm_touch"></a>

```rust
fn arm_touch(prior: Option<u64>, user: String, path: PathBuf) -> Retry
```

The `arm_touch` function builds a touch retry from `prior`.
`arm_delay` chooses the wait. The retry keeps `user`, `path`, that wait, and the instant.
It does not open `path`. It returns the retry.

### open_delay

<a id="function-open_delay"></a>

```rust
fn open_delay(retry: &Option<Retry>) -> Option<u64>
```

The `open_delay` function returns the wait stored on an open retry.
An open retry returns its millisecond count. Any other `retry`, including none, returns nothing.
It does not change `retry`. It returns that count or nothing.

### pour_delay

<a id="function-pour_delay"></a>

```rust
fn pour_delay(retry: &Option<Retry>) -> Option<u64>
```

The `pour_delay` function returns the wait stored on a pour retry.
A pour retry returns its millisecond count. Any other `retry`, including none, returns nothing.
It does not change `retry`. It returns that count or nothing.

### touch_delay

<a id="function-touch_delay"></a>

```rust
fn touch_delay(retry: &Option<Retry>) -> Option<u64>
```

The `touch_delay` function returns the wait stored on a touch retry.
A touch retry returns its millisecond count. Any other `retry`, including none, returns nothing.
It does not change `retry`. It returns that count or nothing.

### next_job

<a id="function-next_job"></a>

```rust
fn next_job(rx: &Receiver<VaultJob>, retry: &mut Option<Retry>) -> Option<VaultJob>
```

The `next_job` function returns the next job, or nothing when `rx` is closed.
An empty `retry` waits on `rx`. A job is returned. A closed channel returns nothing. A pending retry that is already due clears `retry` and returns that retry's job. A pending retry that is not due waits on `rx` until the instant. A job that arrives first is returned and `retry` stays. A timeout clears `retry` and returns the retry's job. A closed channel returns nothing and leaves `retry`.
It does not run the job. It returns that job or nothing.

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.
