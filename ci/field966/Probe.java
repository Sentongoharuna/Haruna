import com.sentongoharuna.pulse.*;
import java.io.*;
import java.nio.file.Files;
import java.util.List;

class Probe {
    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        var checks = Field966.INSTANCE;
        if (args.length > 1) {
            int nominal = Integer.parseInt(args[1]);
            boolean fractional = args[2].equals("fractional");
            double goal = Film961.INSTANCE.rate(nominal,true);
            List<Long> pts = Files.readAllLines(new File(dir,"times").toPath())
                .stream().map(Long::valueOf).sorted().toList();
            var verdict = Cadence962.INSTANCE.inspect(pts,nominal,true,false);
            if (!verdict.getState().equals(fractional ? "Requested rate measured" : "Rounded to whole fps"))
                throw new AssertionError(verdict);
            double measured = checks.window(pts,120);
            double worst = checks.worst(pts,goal);
            if (Math.abs(measured-(fractional?goal:nominal))>0.00001 || worst < 0 || worst > 0.065)
                throw new AssertionError("Window mismatch");
            System.out.printf(java.util.Locale.ROOT, "%d frames at %.6f fps, %s%n",pts.size(),measured,verdict.getState());
            return;
        }
        // An artificial inverse ramp makes both a missing LUT and a double application visible.
        File saved = new File(dir,"saved.cube"), verified = new File(dir,"verified.cube");
        StringBuilder cube = new StringBuilder("LUT_3D_SIZE 2\n");
        for (int i=0;i<8;i++) cube.append(1-(i&1)).append(" ").append(1-(i>>1&1))
            .append(" ").append(1-(i>>2&1)).append("\n");
        if (checks.importCube(new ByteArrayInputStream(cube.toString().getBytes()),saved)!=2)
            throw new AssertionError();
        var store = Log962.INSTANCE;
        String fingerprint = store.digest(saved);
        store.copyVerified(saved,verified,fingerprint);
        Files.writeString(saved.toPath(),cube+"# changed\n");
        try {
            store.copyVerified(saved,new File(dir,"bad.cube"),fingerprint);
            throw new AssertionError("Changed file accepted");
        } catch (IllegalArgumentException expected) {}
        for (String range : new String[]{"pc","tv"}) {
            if (!store.matches(Field966.declared,"unknown","bt2020nc","bt2020","yuv420p10le",range))
                throw new AssertionError();
            String graph = Render943.INSTANCE.graph(dir,new Recipe943(),1.,null,verified,false,-1,false,
                "bt2020nc",range,Render943.Delivery.Archive,()->false);
            Files.writeString(new File(dir,range).toPath(),graph);
        }
    }
}
