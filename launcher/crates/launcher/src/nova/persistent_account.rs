//! Transactional account persistence policy. No session-only fallback on vault failure.
//! Adapters use the OS credential service; tests use a synthetic in-memory vault.
use anyhow::{bail, Result};

pub trait Vault {
    fn read(&self) -> Result<Option<String>>;
    fn write(&self, value: &str) -> Result<()>;
    fn remove(&self) -> Result<()>;
}
fn restore(vault: &impl Vault, previous: &Option<String>) -> Result<()> {
    match previous { Some(value) => vault.write(value), None => vault.remove() }
}
/// Commit the credential before the non-secret profile selection. Caller must keep
/// live account state unchanged until success, and retain the instance lock.
/// Provider errors are deliberately not interpolated: they must not echo secrets.
pub fn commit(vault: &impl Vault, value: &str, activate: impl FnOnce() -> Result<()>) -> Result<()> {
    let previous = vault.read().map_err(|_| anyhow::anyhow!("OS-Kontospeicher nicht lesbar; vorhandenes Konto bleibt unverändert"))?;
    if vault.write(value).is_err() {
        if restore(vault, &previous).is_err() {
            bail!("OS-Kontospeicher konnte nicht schreiben oder Wiederherstellung bestätigen; vorhandene Profilauswahl unverändert, keine Anmeldung nur im Arbeitsspeicher");
        }
        bail!("OS-Kontospeicher konnte nicht schreiben; vorheriger Eintrag wiederhergestellt, keine Anmeldung nur im Arbeitsspeicher");
    }
    if activate().is_err() {
        if restore(vault, &previous).is_err() {
            bail!("Profilauswahl konnte nicht gespeichert und OS-Kontorücknahme nicht bestätigt werden; kein neues Konto aktiviert");
        }
        bail!("Profilauswahl konnte nicht gespeichert werden; vorheriger OS-Kontoeintrag wiederhergestellt, kein neues Konto aktiviert");
    }
    Ok(())
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::cell::{Cell, RefCell};
    struct Fake { value: RefCell<Option<String>>, read_fails: bool, fail_writes: Cell<usize>, partial_failure: bool, removes: Cell<usize> }
    impl Fake {
        fn old(value: Option<&str>) -> Self { Self { value: RefCell::new(value.map(str::to_owned)), read_fails: false, fail_writes: Cell::new(0), partial_failure: false, removes: Cell::new(0) } }
    }
    impl Vault for Fake {
        fn read(&self) -> Result<Option<String>> { if self.read_fails {bail!("sensitive provider detail");} Ok(self.value.borrow().clone()) }
        fn write(&self, value: &str) -> Result<()> {
            if self.fail_writes.get() > 0 {
                self.fail_writes.set(self.fail_writes.get()-1);
                if self.partial_failure { *self.value.borrow_mut()=Some(value.into()); }
                bail!("secret provider payload");
            }
            *self.value.borrow_mut()=Some(value.into());Ok(())
        }
        fn remove(&self) -> Result<()> {self.removes.set(self.removes.get()+1);*self.value.borrow_mut()=None;Ok(())}
    }
    #[test] fn locked_read_never_writes_or_activates_and_preserves_original() {
        let mut v=Fake::old(Some("old-secret"));v.read_fails=true;
        let e=commit(&v,"new-secret",||panic!("must not activate")).unwrap_err();
        assert_eq!(*v.value.borrow(),Some("old-secret".into()));assert!(!e.to_string().contains("sensitive"));
    }
    #[test] fn failed_or_partial_write_rolls_back_without_activation() {
        for partial in [false,true] {
            let mut v=Fake::old(Some("old-secret"));v.partial_failure=partial;v.fail_writes.set(1);
            let e=commit(&v,"new-secret",||panic!("must not activate")).unwrap_err();
            assert_eq!(*v.value.borrow(),Some("old-secret".into()));assert!(!e.to_string().contains("new-secret"));assert!(!e.to_string().contains("provider payload"));
        }
    }
    #[test] fn failed_profile_selection_restores_previous_or_removes_new_entry() {
        for previous in [None,Some("old-secret")] {
            let v=Fake::old(previous);
            assert!(commit(&v,"new-secret",||bail!("profile path failure")).is_err());
            assert_eq!(*v.value.borrow(),previous.map(str::to_owned));
            assert_eq!(v.removes.get(),if previous.is_none(){1}else{0});
        }
    }
    #[test] fn success_persists_before_activation_and_never_deletes_original_first() {
        let v=Fake::old(Some("old-secret"));let active=Cell::new(false);
        commit(&v,"new-secret",||{assert_eq!(*v.value.borrow(),Some("new-secret".into()));active.set(true);Ok(())}).unwrap();
        assert!(active.get());assert_eq!(v.removes.get(),0);
    }
    #[test] fn rollback_failure_is_not_success_and_never_calls_activation() {
        let v=Fake::old(Some("old-secret"));v.fail_writes.set(2);
        let error=commit(&v,"new-secret",||panic!("must not activate")).unwrap_err().to_string();
        assert!(error.contains("nicht bestätigt") || error.contains("nicht schreiben"));
        assert_eq!(*v.value.borrow(),Some("old-secret".into()));
    }
}
