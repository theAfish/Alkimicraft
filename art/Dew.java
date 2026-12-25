import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

// java art/Dew.java src/main/resources/assets/alkimicraft/textures
class Dew {
    public static void main(String[] args) throws Exception {
        int[] ink = {0, 0xff433529, 0xff70532a, 0xff9b792b, 0xffd9a739, 0xffffda68, 0xfffff4bc};
        String[] rows = {
            "0000000110000000", "0000001461000000", "0000001551000000", "0000016554100000",
            "0000016554100100", "0000146555311610", "0001466555430100", "0014665544443100",
            "0014655443443100", "0014556544432100", "0013444433322100", "0012333322221100",
            "0001222222311000", "0000113331100000", "0000001110000000"
        };
        var image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < rows.length; y++)
            for (int x = 0; x < 16; x++) image.setRGB(x, y, ink[rows[y].charAt(x) - '0']);
        ImageIO.write(image, "png", new File(args[0], "item/soot_dew.png"));
    }
}
