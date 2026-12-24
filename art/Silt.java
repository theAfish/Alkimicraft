import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import static java.lang.Math.*;

// Two seamlessly repeating waves of suspended particles and thin surface scum.
class Silt {
    static final double TAU = 2 * PI;
    static int texel(int x, int y, int frame, boolean flow) {
        double t = TAU * frame / 32;
        double u = TAU * (x % 16) / 16, v = TAU * (y % 16) / 16 - (flow ? t : 0);
        double a = sin(2*u + v + .49*cos(t)) + .63*cos(u - 2*v + .7*sin(t));
        double b = cos(3*v + sin(u + t) + .6*a) + .52*sin(3*u + 4*v - t);
        double grain = sin(7*u + 3*v + .4*sin(t)) * cos(7*v - 4*u + .6*cos(t));
        double silt = a + .68*b + .42*grain;
        int d = (int)round(1.8*silt) * 5;
        int r = 104+d, g = 100+d, blue = 61+d/2, alpha=192+d;
        if (a < -.7) { r-=12; g+=1; blue+=9; }
        if (b > 1.15 && a > -.6) { r+=23; g+=17; blue+=11; alpha+=15; }
        if (grain > .76 && b > .5) { r=198; g=176; blue=110; alpha=226; }
        return alpha<<24 | r<<16 | g<<8 | blue;
    }
    public static void main(String[] args) throws Exception {
        for(boolean flow : new boolean[]{false,true}) {
            int w = flow ? 32 : 16;
            BufferedImage film = new BufferedImage(w, w*32, BufferedImage.TYPE_INT_ARGB);
            for(int f=0;f<32;f++) for(int y=0;y<w;y++) for(int x=0;x<w;x++)
                film.setRGB(x, y+w*f, texel(x,y,f,flow));
            ImageIO.write(film,"png",new File(args[0]+"/toxic_sewage_"+(flow?"flow":"still")+".png"));
        }
    }
}
