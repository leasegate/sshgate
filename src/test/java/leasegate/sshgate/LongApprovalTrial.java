package leasegate.sshgate;

import leasegate.core.access.AnchorCategory;
import leasegate.core.access.DurationCaps;

/// A login to one named server may be approved for a day under a long-lived anchor, whatever the hop
/// and descendant caps say; everything else keeps its caps. Pure rules, no window and no ssh.
/// java -cp <classes> leasegate.sshgate.LongApprovalTrial
public class LongApprovalTrial {

    static int failed;
    static final SshRules RULES = new SshRules(null);
    static final SshScope NAMED = new SshScope("key1", "server.example", null, null);
    static final SshScope ANY = new SshScope("key1", null, null, null);

    static int cap(AnchorCategory c, int hops, int descendants, SshScope s) { return DurationCaps.compute(c, hops, descendants, s, RULES).minutes(); }

    public static void main(String[] args) {
        check("an agent session, 5 hops away with 6 live children, earns a day for a named server", cap(AnchorCategory.AGENT_SESSION, 5, 6, NAMED) == 1440);
        check("an app with 4 live ssh children earns a day for a named server", cap(AnchorCategory.ORDINARY_PROCESS, 3, 4, NAMED) == 1440);
        check("an anchor with 30 or more live descendants stays unselectable", cap(AnchorCategory.AGENT_SESSION, 2, 30, NAMED) == 0);
        check("a shell or tab stays at its own 30 minutes", cap(AnchorCategory.SHELL_OR_TAB, 2, 1, NAMED) == 30);
        check("a terminal host stays at zero", cap(AnchorCategory.TERMINAL_HOST, 2, 1, NAMED) == 0);
        check("the session root stays at zero", cap(AnchorCategory.SESSION_ROOT, 2, 1, NAMED) == 0);
        check("a key for any host stays at an hour, even under an agent session", cap(AnchorCategory.AGENT_SESSION, 2, 1, ANY) == 60);
        check("four hours or less needs no passphrase for a named server", !RULES.needsPassphrase(NAMED, 240) && !RULES.needsPassphrase(NAMED, 30));
        check("more than four hours needs the passphrase", RULES.needsPassphrase(NAMED, 480) && RULES.needsPassphrase(NAMED, 1440));
        check("a key for any host always needs the passphrase", RULES.needsPassphrase(ANY, 30));

        System.out.println(failed == 0 ? "ALL CHECKS PASSED" : failed + " FAILED");
        System.exit(failed == 0 ? 0 : 1);
    }

    static void check(String label, boolean ok) {
        if (!ok) failed++;
        System.out.println((ok ? "ok - " : "FAILED - ") + label);
    }
}
