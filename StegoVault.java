import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Scanner;

public class StegoVault {

    // Generate AES key from password
    public static SecretKeySpec generateKey(String password) throws Exception {
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        byte[] key = sha.digest(password.getBytes(StandardCharsets.UTF_8));
        byte[] key16 = new byte[16];
        System.arraycopy(key, 0, key16, 0, 16);
        return new SecretKeySpec(key16, "AES");
    }

    // Encrypt message
    public static String encrypt(String message, String password) throws Exception {
        SecretKeySpec key = generateKey(password);
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, key);
        byte[] encrypted = cipher.doFinal(message.getBytes());
        return Base64.getEncoder().encodeToString(encrypted);
    }

    // Decrypt message
    public static String decrypt(String encrypted, String password) throws Exception {
        SecretKeySpec key = generateKey(password);
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, key);
        byte[] decoded = Base64.getDecoder().decode(encrypted);
        return new String(cipher.doFinal(decoded));
    }

    // Hide encrypted message in image
    public static void hideMessage(String inputImage, String outputImage, String message) throws Exception {

        BufferedImage image = ImageIO.read(new File(inputImage));

        byte[] data = message.getBytes(StandardCharsets.UTF_8);
        int dataLength = data.length;

        int width = image.getWidth();
        int height = image.getHeight();

        int dataIndex = 0;
        int bitIndex = 0;

        outerLoop:
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                int pixel = image.getRGB(x, y);

                if (dataIndex < dataLength) {

                    int bit = (data[dataIndex] >> (7 - bitIndex)) & 1;

                    pixel = (pixel & 0xFFFFFFFE) | bit;

                    image.setRGB(x, y, pixel);

                    bitIndex++;

                    if (bitIndex == 8) {
                        bitIndex = 0;
                        dataIndex++;
                    }

                } else {
                    break outerLoop;
                }
            }
        }

        ImageIO.write(image, "png", new File(outputImage));

        System.out.println("Message successfully hidden in image.");
        System.out.println("Encrypted message length: " + dataLength);
    }

    // Extract hidden message
    public static String extractMessage(String imagePath, int messageLength) throws Exception {

        BufferedImage image = ImageIO.read(new File(imagePath));

        int width = image.getWidth();
        int height = image.getHeight();

        byte[] result = new byte[messageLength];

        int byteIndex = 0;
        int bitIndex = 0;

        for (int y = 0; y < height && byteIndex < messageLength; y++) {
            for (int x = 0; x < width && byteIndex < messageLength; x++) {

                int pixel = image.getRGB(x, y);

                int bit = pixel & 1;

                result[byteIndex] = (byte)((result[byteIndex] << 1) | bit);

                bitIndex++;

                if (bitIndex == 8) {
                    bitIndex = 0;
                    byteIndex++;
                }
            }
        }

        return new String(result);
    }

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        try {

            System.out.println("===== STEGOVAULT =====");
            System.out.println("1. Hide Message in Image");
            System.out.println("2. Extract Message from Image");

            int choice = scanner.nextInt();
            scanner.nextLine();

            if (choice == 1) {

                System.out.print("Enter message to hide: ");
                String message = scanner.nextLine();

                System.out.print("Enter password: ");
                String password = scanner.nextLine();

                String encrypted = encrypt(message, password);

                System.out.print("Enter input image path: ");
                String inputImage = scanner.nextLine();

                System.out.print("Enter output image path: ");
                String outputImage = scanner.nextLine();

                hideMessage(inputImage, outputImage, encrypted);

                System.out.println("Save this encrypted length for decryption: " + encrypted.length());

            }

            else if (choice == 2) {

                System.out.print("Enter stego image path: ");
                String imagePath = scanner.nextLine();

                System.out.print("Enter encrypted message length: ");
                int length = scanner.nextInt();
                scanner.nextLine();

                System.out.print("Enter password: ");
                String password = scanner.nextLine();

                String extracted = extractMessage(imagePath, length);

                String decrypted = decrypt(extracted, password);

                System.out.println("Hidden Message: " + decrypted);
            }

        } catch (Exception e) {
            System.out.println("Error: Wrong password or corrupted image.");
        }
    }
}