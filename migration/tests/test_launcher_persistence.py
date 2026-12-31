"""Current launcher persistence wiring contracts; native/provider acceptance is separate."""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[2]
SOURCE=ROOT/'launcher/crates/launcher/src/nova.rs'


class LauncherPersistenceContracts(unittest.TestCase):
    def test_login_requires_persistence_and_commits_before_live_account_activation(self):
        source=SOURCE.read_text()
        login=source[source.index('async fn nova_login('):source.index('fn nova_cancel_login(')]
        self.assertIn('if !remember',login)
        self.assertLess(login.index('if !remember'),login.index('auth_msa_device_code'))
        self.assertLess(login.index('persist_account(&account, Some(path)).await.map_err(error)?'),login.index('*state.account.lock().unwrap() = Some(account)'))
        self.assertNotIn('Selection::None',login)
        self.assertNotIn('.is_ok()',login)
        self.assertNotIn('delete_credential()',login)

    def test_refresh_failure_aborts_before_new_live_state_or_game_start(self):
        source=SOURCE.read_text()
        play=source[source.index('async fn play('):]
        save=play.index('save_account(&updated).await.context(')
        self.assertLess(save,play.index('*state.account.lock().unwrap() = Some(updated)'))
        self.assertLess(save,play.index('launcher::launch('))
        self.assertIn('ensure!(state.remember.load(Ordering::SeqCst)',play)
        self.assertNotIn('Erneuerte Sitzung nur im Arbeitsspeicher',play)
        self.assertNotIn('save_account(&updated).await.is_err()',play)

    def test_failed_restore_does_not_clear_previous_state_or_choose_another_profile(self):
        source=SOURCE.read_text()
        restore=source[source.index('async fn nova_restore_account('):source.index('async fn nova_offline_profile(')]
        prefix=restore[:restore.index('match selection')]
        self.assertNotIn('*state.account.lock().unwrap() = None',prefix)
        self.assertIn('if required { return Err(',restore)
        self.assertNotIn('Anmeldung funktioniert für diese Sitzung',restore)
        self.assertNotIn('profiles::select(',restore)

    def test_vault_transaction_reads_before_write_and_rolls_back_selection_failure(self):
        helper=(ROOT/'launcher/crates/launcher/src/nova/persistent_account.rs').read_text()
        commit=helper[helper.index('pub fn commit('):helper.index('#[cfg(test)]')]
        self.assertLess(commit.index('vault.read()'),commit.index('vault.write(value)'))
        self.assertLess(commit.index('vault.write(value)'),commit.index('activate()'))
        self.assertEqual(commit.count('restore(vault, &previous)'),2)
        self.assertNotIn('std::fs',helper)
        self.assertNotIn('println!',helper)
        self.assertNotIn('write_all',helper)
        self.assertIn('partial_failure',helper)
        self.assertIn('rollback_failure_is_not_success',helper)
