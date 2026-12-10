package leasegate.sshgate;

import java.nio.file.Files;

import leasegate.core.access.PassphraseGate;
import leasegate.sshagent.AgentKey;
import leasegate.sshagent.VaultKeys;
import leasegate.vault.Vault;

/// For a CI runner only: gives a machine with no sshgate yet a settings file, a passphrase, a vault and
/// one new key, so the tray can be driven. Refuses to touch an existing home.
public class PrepareTrialHome {

    public static void main(String[] args) throws Exception {
        if (Files.exists(Places.settings())) throw new IllegalStateException("not on a machine that already has " + Places.settings());
        Files.createDirectories(Places.home());
        Files.writeString(Places.settings(), "[[key]]\nid = \"trial\"\nlabel = \"trial key\"\n");
        new PassphraseGate(Places.home().resolve("passphrase.json")).setInitialPassphrase(args[0]);
        try (var vault = Vault.create(Places.home().resolve("vault.json"), args[0]).vault()) {
            new VaultKeys(vault, Places.keysDir()).put("trial", AgentKey.generate("trial"));
        }
        System.out.println("prepared " + Places.home());
    }
}
