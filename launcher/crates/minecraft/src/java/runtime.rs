/*
 * This file is part of LiquidLauncher (https://github.com/CCBlueX/LiquidLauncher)
 *
 * Copyright (c) 2015 - 2024 CCBlueX
 *
 * LiquidLauncher is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidLauncher is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidLauncher. If not, see <https://www.gnu.org/licenses/>.
 */

use anyhow::{bail, ensure, Context, Result};
use std::fs::File;
use std::path::{Path, PathBuf};
use std::process::Stdio;
use tokio::fs;
use tokio::io::{AsyncBufReadExt, AsyncRead, AsyncReadExt, BufReader};
use tokio::process::{Child, Command};
use tokio::sync::oneshot::Receiver;
use tokio::{pin, select};
use tracing::debug;

/// Linux can briefly retain an unpacker's writable descriptor after asynchronous
/// extraction/fork. Retry only ETXTBSY (before successful exec), never a JVM exit.
pub(super) async fn executable_output(command: &mut Command) -> std::io::Result<std::process::Output> {
    for attempt in 0..10 {
        let result = command.output().await;
        #[cfg(target_os = "linux")]
        if result.as_ref().is_err_and(|error| error.raw_os_error() == Some(26)) && attempt < 9 {
            tokio::time::sleep(std::time::Duration::from_millis(20)).await;
            continue;
        }
        #[cfg(not(target_os = "linux"))]
        let _ = attempt;
        return result;
    }
    unreachable!("the final exec attempt always returns")
}

// wait() can win select! while the final native crash message is still buffered.
// Descendants may inherit a pipe, so do not wait indefinitely for its EOF.
async fn drain_exit_output<R: AsyncRead + Unpin, D>(
    reader: &mut R, pending: &mut Vec<u8>, callback: fn(&D, &[u8]) -> Result<()>, data: &D,
) {
    let mut limited = reader.take(256 * 1024);
    let _ = tokio::time::timeout(std::time::Duration::from_millis(500),
        limited.read_to_end(pending)).await;
    if !pending.is_empty() { let _ = callback(data, pending); }
    pending.clear();
}

pub struct JavaRuntime {
    path: PathBuf,
    /// Kept open by the game, see `lease` in `jre_downloader`.
    lease: Option<File>,
}

impl JavaRuntime {
    pub fn new(path: PathBuf) -> JavaRuntime {
        Self { path, lease: None }
    }

    pub(super) fn leased(path: PathBuf, lease: File) -> Self {
        Self {
            path,
            lease: Some(lease),
        }
    }

    pub fn path(&self) -> &Path {
        &self.path
    }

    /// Verify the executable itself; a cache directory name is not a Java version check.
    pub async fn verify_major(&self, expected: u32) -> Result<()> {
        let executable = if cfg!(windows) && self.path.file_name().is_some_and(|name| name.to_string_lossy().eq_ignore_ascii_case("javaw.exe")) {
            self.path.with_file_name("java.exe")
        } else { self.path.clone() };
        let mut command = Command::new(executable);
        command.arg("-version").kill_on_drop(true);
        let output = tokio::time::timeout(std::time::Duration::from_secs(10),
            executable_output(&mut command)).await
            .context("Java version check timed out")??;
        let text = format!("{}\n{}", String::from_utf8_lossy(&output.stderr), String::from_utf8_lossy(&output.stdout));
        let version = text.split('"').nth(1).and_then(super::JavaVersion::parse).context("Java version not recognized")?;
        ensure!(output.status.success() && version.major() == expected, "This Minecraft installation requires Java {expected}; selected Java is {}", version.major());
        Ok(())
    }

    pub async fn execute(&self, arguments: Vec<String>, game_dir: &Path) -> Result<Child> {
        if !fs::try_exists(&self.path).await? {
            bail!("Java runtime not found at: {}", self.path.display());
        }

        debug!("Executing Java runtime: {}", self.path.display());

        let mut command = Command::new(&self.path);
        command.kill_on_drop(true); // Cancelled launch futures must not leave an orphan game.
        if let Some(lease) = &self.lease {
            // As its standard input the game inherits the lease, and holds it after the launcher quits.
            command.stdin(Stdio::from(lease.try_clone()?));
        }
        command.current_dir(game_dir);
        command.args(arguments);

        command.stderr(Stdio::piped()).stdout(Stdio::piped());

        let child = command.spawn()?;
        Ok(child)
    }

    pub async fn handle_io<D: Send + Sync>(
        &self,
        running_task: &mut Child,
        on_stdout: fn(&D, &[u8]) -> Result<()>,
        on_stderr: fn(&D, &[u8]) -> Result<()>,
        terminator: Receiver<()>,
        data: &D,
    ) -> Result<()> {
        let mut stdout = BufReader::new(running_task.stdout.take().unwrap());
        let mut stderr = BufReader::new(running_task.stderr.take().unwrap());

        // Kept across iterations: `read_until` leaves a line read in part in them when cancelled.
        let mut stdout_line = Vec::new();
        let mut stderr_line = Vec::new();

        pin!(terminator);
        let mut stdout_open = true;
        let mut stderr_open = true;

        loop {
            select! {
                read_len = stdout.read_until(b'\n', &mut stdout_line), if stdout_open => {
                    let read_len = read_len?;
                    stdout_open = read_len > 0;
                    if stdout_open {
                        let _ = on_stdout(&data, &stdout_line);
                    }
                    stdout_line.clear();
                },
                read_len = stderr.read_until(b'\n', &mut stderr_line), if stderr_open => {
                    let read_len = read_len?;
                    stderr_open = read_len > 0;
                    if stderr_open {
                        let _ = on_stderr(&data, &stderr_line);
                    }
                    stderr_line.clear();
                },
                _ = &mut terminator => {
                    running_task.kill().await?;
                    break;
                },
                exit_status = running_task.wait() => {
                    let status = exit_status?;
                    tokio::join!(
                        drain_exit_output(&mut stdout, &mut stdout_line, on_stdout, data),
                        drain_exit_output(&mut stderr, &mut stderr_line, on_stderr, data),
                    );
                    debug!("Process exited: {status}");
                    if !status.success() && status.code() != Some(-1073740791) {
                        // Preserve Unix signals instead of replacing them with a made-up
                        // code (7900), which hid native Cocoa/graphics failures in CI.
                        bail!("Process exited unsuccessfully: {status}.");
                    }
                    break;
                },
            }
        }
        Ok(())
    }
}

#[cfg(all(test, unix))]
mod tests {
    use super::*;
    use std::time::Duration;

    fn ignore(_: &(), _: &[u8]) -> Result<()> { Ok(()) }
    fn child(script: &str) -> Child {
        Command::new("sh").args(["-c", script]).stdout(Stdio::piped()).stderr(Stdio::piped()).spawn().unwrap()
    }

    #[cfg(target_os = "linux")]
    #[tokio::test]
    async fn temporary_unpack_writer_is_retried_but_persistent_busy_file_fails() {
        use std::os::unix::fs::PermissionsExt;
        let dir = tempfile::tempdir().unwrap();
        let path = dir.path().join("java");
        std::fs::write(&path, "#!/bin/sh\nprintf 'openjdk version \"25.0.1\"\\n' >&2\n").unwrap();
        std::fs::set_permissions(&path, std::fs::Permissions::from_mode(0o755)).unwrap();
        let writer = std::fs::OpenOptions::new().write(true).open(&path).unwrap();
        assert_eq!(Command::new(&path).output().await.unwrap_err().raw_os_error(), Some(26));
        let release = tokio::spawn(async move {
            tokio::time::sleep(Duration::from_millis(60)).await;
            drop(writer);
        });
        JavaRuntime::new(path.clone()).verify_major(25).await.unwrap();
        release.await.unwrap();
        let _writer = std::fs::OpenOptions::new().write(true).open(&path).unwrap();
        let error = tokio::time::timeout(Duration::from_secs(2),
            executable_output(&mut Command::new(&path))).await.unwrap().unwrap_err();
        assert_eq!(error.raw_os_error(), Some(26));
    }

    #[tokio::test]
    async fn executable_major_is_verified_not_its_cache_name() {
        use std::os::unix::fs::PermissionsExt;
        let dir = tempfile::tempdir().unwrap(); let path = dir.path().join("java");
        for (version, valid) in [("25.0.1", true), ("21.0.9", false), ("invalid", false)] {
            std::fs::write(&path, format!("#!/bin/sh\nprintf 'openjdk version \"{version}\"\\n' >&2\n")).unwrap();
            std::fs::set_permissions(&path, std::fs::Permissions::from_mode(0o755)).unwrap();
            assert_eq!(JavaRuntime::new(path.clone()).verify_major(25).await.is_ok(), valid);
        }
    }

    #[tokio::test]
    async fn closed_pipes_still_wait_for_process_exit() {
        let runtime = JavaRuntime::new("unused".into());
        let mut process = child("exec 1>&- 2>&-; sleep 0.2; exit 0");
        let (_sender, receiver) = tokio::sync::oneshot::channel();
        tokio::time::timeout(Duration::from_secs(5), runtime.handle_io(&mut process, ignore, ignore, receiver, &())).await.unwrap().unwrap();
        assert!(process.try_wait().unwrap().unwrap().success());
    }

    #[tokio::test]
    async fn nonzero_game_exit_is_reported() {
        let runtime = JavaRuntime::new("unused".into());
        let mut process = child("printf 'game error\\n' >&2; exit 7");
        let (_sender, receiver) = tokio::sync::oneshot::channel();
        let result = tokio::time::timeout(Duration::from_secs(5), runtime.handle_io(&mut process, ignore, ignore, receiver, &())).await.unwrap();
        assert!(result.unwrap_err().to_string().contains('7'));
    }

    #[tokio::test]
    async fn already_exited_child_preserves_both_final_output_tails() {
        fn collect(data: &std::sync::Mutex<Vec<u8>>, bytes: &[u8]) -> Result<()> {
            data.lock().unwrap().extend_from_slice(bytes); Ok(())
        }
        let runtime = JavaRuntime::new("unused".into());
        for _ in 0..20 {
            let mut process = child("printf 'final stdout'; printf 'native abort reason' >&2; exit 7");
            process.wait().await.unwrap();
            let (_sender, receiver) = tokio::sync::oneshot::channel();
            let output = std::sync::Mutex::new(Vec::new());
            let result = runtime.handle_io(&mut process, collect, collect, receiver, &output).await;
            assert!(result.unwrap_err().to_string().contains('7'));
            let text = String::from_utf8(output.into_inner().unwrap()).unwrap();
            assert!(text.contains("final stdout") && text.contains("native abort reason"), "{text}");
        }
    }

    #[tokio::test]
    async fn inherited_pipe_cannot_hang_final_output_drain() {
        let runtime = JavaRuntime::new("unused".into());
        let mut process = child("sleep 2 & exit 7");
        process.wait().await.unwrap();
        let (_sender, receiver) = tokio::sync::oneshot::channel();
        let result = tokio::time::timeout(Duration::from_millis(1500),
            runtime.handle_io(&mut process, ignore, ignore, receiver, &())).await.unwrap();
        assert!(result.unwrap_err().to_string().contains('7'));
    }

    #[tokio::test]
    async fn signal_exit_is_not_reported_as_a_fabricated_numeric_code() {
        let runtime = JavaRuntime::new("unused".into());
        let mut process = child("kill -TERM $$");
        let (_sender, receiver) = tokio::sync::oneshot::channel();
        let result = runtime.handle_io(&mut process, ignore, ignore, receiver, &()).await.unwrap_err().to_string();
        assert!(result.contains("signal"), "{result}");
        assert!(!result.contains("7900"));
    }

    #[tokio::test]
    async fn stop_kills_and_reaps_child() {
        let runtime = JavaRuntime::new("unused".into());
        let mut process = child("exec sleep 30");
        let (sender, receiver) = tokio::sync::oneshot::channel();
        sender.send(()).unwrap();
        tokio::time::timeout(Duration::from_secs(5), runtime.handle_io(&mut process, ignore, ignore, receiver, &())).await.unwrap().unwrap();
        assert!(process.try_wait().unwrap().is_some());
    }
}
