"""Exercise DU's compiled mask expressions using a JDK, FFmpeg and NumPy."""
import os
from pathlib import Path
import subprocess as sp
from tempfile import TemporaryDirectory
import numpy as np

probe = """
import com.sentongoharuna.pulse.*;
import java.util.List;
import kotlin.Pair;

class Masks {
    public static void main(String[] args) {
        var l = new Layer943();
        if (!Refine943.INSTANCE.trace(l,List.of(new Pair<>(300,300),new Pair<>(700,300),
            new Pair<>(700,700),new Pair<>(300,700)))) throw new AssertionError();
        l.pin(0,50,50);
        l.pin(1000,80,50);
        var other = l.outside971();
        System.out.println(l.expression(1.,null));
        System.out.println(other.expression(1.,null));
        var gradient = new Layer943();
        gradient.set("Shape",1);
        gradient.set("Feather",95);
        gradient.set("Width",42);
        gradient.set("Height",38);
        System.out.println(gradient.expression(1.,null));
        gradient.set("Shape",3);
        gradient.set("Height",50);
        System.out.println(gradient.expression(1.,null));
    }
}
"""
root = Path(__file__).resolve().parents[1]
jar = next((Path(os.getenv("GRADLE_USER_HOME",Path.home()/".gradle"))/
    "caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.2.20").rglob("*.jar"))
classes = Path(os.getenv("DU_APP_BUILD",root/"app/build"))/"tmp/kotlin-classes/debug"
jdk = Path(os.environ["JAVA_HOME"])/"bin"
with TemporaryDirectory() as tmp:
    java = Path(tmp)/"Masks.java"
    java.write_text(probe)
    cp = os.pathsep.join(map(str,[classes,jar,tmp]))
    sp.run([jdk/"javac","-cp",cp,java],check=True)
    expressions = sp.check_output([jdk/"java","-cp",cp,"Masks"],text=True).splitlines()

def render(expression, blur):
    chain = "format=gray16le,geq=lum='65535*("+expression+")'"
    if blur:
        chain += ",gblur=sigma=3.25"
    raw = sp.check_output(["ffmpeg","-v","error","-f","lavfi","-i","color=s=192x192:r=4",
                           "-vf",chain,"-frames:v","5","-pix_fmt","gray16le","-f","rawvideo","-"])
    return np.frombuffer(raw,dtype="<u2").reshape(5,192,192)/65535.

subject, outside, radial, linear = [render(x,i<2) for i,x in enumerate(expressions)]
delta = np.max(np.abs(subject+outside-1))
assert delta < .001, delta
assert subject[0,96,96]>.98 and subject[-1,96,96]<.02 and subject[-1,96,150]>.98
assert radial[0,96,96]>.98 and radial[0,4,4]<.01 and .1<radial[0,96,142]<.8
assert linear[0,2,8]>.95 and linear[0,48,8]>.4 and linear[0,160,8]<.01
print(f"Moving outline and inverse, radial and linear masks passed. Maximum sum error {delta:.6f}.")
