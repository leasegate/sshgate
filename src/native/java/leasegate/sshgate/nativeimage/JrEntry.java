package leasegate.sshgate.nativeimage;

import leasegate.sshgate.SshgateMain;
import org.graalvm.nativeimage.IsolateThread;
import org.graalvm.nativeimage.c.function.CEntryPoint;
import org.graalvm.nativeimage.c.type.*;
import org.graalvm.word.WordFactory;

import java.nio.charset.StandardCharsets;

/// What jr calls in the shared library.
public final class JrEntry {

    @CEntryPoint(name = "jr_main")
    static int jrMain(IsolateThread thread, int argc, CCharPointerPointer argv) {
        var args = new String[argc];
        for (var i = 0; i < argc; i++) args[i] = utf8(argv.read(i));
        // AWT (the tray icon) is a set of DLLs native-image writes beside this one; they are looked for there
        var self = System.getenv("JR_NATIVE_DLL");
        if (self != null) {
            var dir = java.nio.file.Path.of(self).toAbsolutePath().getParent().toString();
            System.setProperty("java.library.path", dir);
            System.setProperty("java.home", dir);
        }
        SshgateMain.main(args);
        return 0;
    }

    @CEntryPoint(name = "jr_set_property")
    static void setProperty(IsolateThread thread, CCharPointer key, CCharPointer value) {
        System.setProperty(utf8(key), utf8(value));
    }

    @CEntryPoint(name = "jr_set_exit_callback")
    static void setExitCallback(IsolateThread thread, ExitCallback callback) {
        Runtime.getRuntime().addShutdownHook(new ExitHookThread(callback));
    }

    static String utf8(CCharPointer p) {
        var n = 0;
        while (p.read(n) != 0) n++;
        return CTypeConversion.toJavaString(p, WordFactory.unsigned(n), StandardCharsets.UTF_8);
    }

    private JrEntry() {}
}
