//! DEBUG-only native target-workspace/IPC probe, never an alternate release installer.
use anyhow::{ensure,Result};
use tauri::{Listener,Manager};
pub fn setup(app:&mut tauri::App,phase:&str)->Result<()>{
    ensure!(super::selected_target()?==unknown_nova_core::targets::Target::Mc26_3,"Target probe requires explicit 26.3");
    let root=super::root()?;ensure!(root.is_absolute(),"Absolute isolated root required");std::fs::create_dir_all(&root)?;
    let marker=root.join(format!("target-smoke-{phase}.json"));ensure!(!marker.try_exists()?,"Stale target probe marker");
    let expected=phase.to_string();let output=marker.clone();let handle=app.handle().clone();
    app.listen("nova-target-smoke",move|event|{
        if let Ok(value)=serde_json::from_str::<serde_json::Value>(event.payload()){
            if value["phase"]!=expected{return;}
            let okay=value["error"].is_null() && value["status"]["minecraft"]=="26.3" && value["status"]["fabric_loader"]=="0.20.1" && value["blocked_packs"]==4 && value["offline_launch_rejected"]==true;
            let _=std::fs::write(&output,event.payload());handle.exit(if okay{0}else{3});
        }
    });
    let script=format!("({})({});",include_str!("target-smoke.js"),serde_json::to_string(phase)?);let handle=app.handle().clone();
    std::thread::spawn(move||{for _ in 0..90{std::thread::sleep(std::time::Duration::from_millis(500));if marker.exists(){return;}if let Some(window)=handle.get_webview_window("main"){let _=window.eval(&script);}}handle.exit(2);});Ok(())
}
