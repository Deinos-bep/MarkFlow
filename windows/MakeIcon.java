import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import markflow.view.Icons;

public class MakeIcon {
    public static void main(String[] args) throws IOException {
        int[] sizes = {16, 24, 32, 48, 64, 128, 256};
        List<byte[]> images = new ArrayList<>();
        for (int size : sizes) {
            ByteArrayOutputStream image = new ByteArrayOutputStream();
            ImageIO.write(Icons.logo(size), "png", image);
            images.add(image.toByteArray());
        }
        try (DataOutputStream file = new DataOutputStream(Files.newOutputStream(Path.of(args[0])))) {
            file.writeShort(0);
            file.writeShort(Short.reverseBytes((short) 1));
            file.writeShort(Short.reverseBytes((short) sizes.length));
            int offset = 6 + 16 * sizes.length;
            for (int i = 0; i < sizes.length; i++) {
                file.writeByte(sizes[i]);
                file.writeByte(sizes[i]);
                file.writeShort(0);
                file.writeShort(Short.reverseBytes((short) 1));
                file.writeShort(Short.reverseBytes((short) 32));
                file.writeInt(Integer.reverseBytes(images.get(i).length));
                file.writeInt(Integer.reverseBytes(offset));
                offset += images.get(i).length;
            }
            for (byte[] image : images) file.write(image);
        }
    }
}
