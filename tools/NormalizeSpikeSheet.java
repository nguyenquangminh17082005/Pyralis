import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/** Standard crop/nearest resize of the generated four-column sheet; preserves alpha. */
public final class NormalizeSpikeSheet {
    public static void main(String[] args) throws Exception {
        var source = ImageIO.read(Path.of(args[0]).toFile());
        int cell = source.getWidth() / 4;
        int top = (source.getHeight() - cell) / 2;
        var sheet = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        var g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int i = 0; i < 4; i++)
            g.drawImage(source, i * 32 + 2, 2, i * 32 + 30, 30, i * cell, top, (i + 1) * cell, top + cell, null);
        g.dispose();
        var output = Path.of("assets/sprites/hazards/spike-trap.png");
        Files.createDirectories(output.getParent()); ImageIO.write(sheet, "png", output.toFile());
        var preview = new BufferedImage(768, 192, BufferedImage.TYPE_INT_ARGB);
        var p = preview.createGraphics();
        p.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        p.drawImage(sheet, 0, 0, 768, 192, null); p.dispose();
        var path = Path.of("art/previews/spike-trap-sheet.png");
        Files.createDirectories(path.getParent()); ImageIO.write(preview, "png", path.toFile());
        // Standalone animation preview (not gameplay): one 4.30-second phase cycle, looping.
        var writer = ImageIO.getImageWritersByFormatName("gif").next();
        try (var stream = ImageIO.createImageOutputStream(Path.of("art/previews/spike-trap-animation.gif").toFile())) {
            writer.setOutput(stream); writer.prepareWriteSequence(null);
            int[] sequence = {0,0,1,2,3,2,1,0};
            int[] delays = {180,90,5,5,35,5,5,105};
            for (int i = 0; i < sequence.length; i++) {
                var canvas = new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
                var graphics = canvas.createGraphics();
                graphics.setColor(new java.awt.Color(38,42,47));graphics.fillRect(0,0,256,256);
                graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                for(int x=0;x<4;x++)for(int y=0;y<4;y++)
                    graphics.drawImage(sheet,x*64,y*64,(x+1)*64,(y+1)*64,sequence[i]*32,0,(sequence[i]+1)*32,32,null);
                if(i==1 || (i>=2 && i<=4)) {
                    graphics.setColor(i==1 ? java.awt.Color.ORANGE : java.awt.Color.RED);
                    graphics.drawRect(0,0,255,255);
                }
                graphics.dispose();
                var metadata = writer.getDefaultImageMetadata(javax.imageio.ImageTypeSpecifier.createFromRenderedImage(canvas),null);
                var tree = (javax.imageio.metadata.IIOMetadataNode)metadata.getAsTree("javax_imageio_gif_image_1.0");
                var control = (javax.imageio.metadata.IIOMetadataNode)tree.getElementsByTagName("GraphicControlExtension").item(0);
                control.setAttribute("delayTime",Integer.toString(delays[i]));
                if(i==0) {
                    var extensions = new javax.imageio.metadata.IIOMetadataNode("ApplicationExtensions");
                    var loop = new javax.imageio.metadata.IIOMetadataNode("ApplicationExtension");
                    loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");
                    loop.setUserObject(new byte[]{1,0,0});extensions.appendChild(loop);tree.appendChild(extensions);
                }
                metadata.setFromTree("javax_imageio_gif_image_1.0",tree);
                writer.writeToSequence(new javax.imageio.IIOImage(canvas,null,metadata),null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
}
