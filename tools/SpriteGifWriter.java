import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.IntFunction;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.ImageWriter;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;

/** Writes offline looping previews at fixed intervals; not part of runtime animation. */
final class SpriteGifWriter {
    static void write(Path path,int durationMs,int stepMs,IntFunction<BufferedImage> render) throws IOException {
        if (stepMs<20 || stepMs%10!=0 || durationMs%stepMs!=0) throw new IllegalArgumentException("GIF intervals must be >=20ms and divide the duration");
        Files.createDirectories(path.getParent());
        ImageWriter writer=ImageIO.getImageWritersByFormatName("gif").next();
        try (ImageOutputStream stream=ImageIO.createImageOutputStream(path.toFile())) {
            writer.setOutput(stream); writer.prepareWriteSequence(null);
            for (int t=0;t<durationMs;t+=stepMs) {
                BufferedImage frame=render.apply(t);
                IIOMetadata meta=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame),null);
                IIOMetadataNode root=(IIOMetadataNode)meta.getAsTree("javax_imageio_gif_image_1.0");
                IIOMetadataNode control=node(root,"GraphicControlExtension");
                control.setAttribute("disposalMethod","doNotDispose"); control.setAttribute("userInputFlag","FALSE");
                control.setAttribute("transparentColorFlag","FALSE"); control.setAttribute("delayTime",Integer.toString(stepMs/10));
                control.setAttribute("transparentColorIndex","0");
                if (t==0) {
                    IIOMetadataNode ext=new IIOMetadataNode("ApplicationExtension");
                    ext.setAttribute("applicationID","NETSCAPE"); ext.setAttribute("authenticationCode","2.0"); ext.setUserObject(new byte[]{1,0,0});
                    node(root,"ApplicationExtensions").appendChild(ext);
                }
                meta.setFromTree("javax_imageio_gif_image_1.0",root); writer.writeToSequence(new IIOImage(frame,null,meta),null);
            }
            writer.endWriteSequence();
        } finally { writer.dispose(); }
    }
    private static IIOMetadataNode node(IIOMetadataNode root,String name) {
        for (int i=0;i<root.getLength();i++) if(root.item(i).getNodeName().equals(name)) return (IIOMetadataNode)root.item(i);
        var child=new IIOMetadataNode(name); root.appendChild(child); return child;
    }
}
