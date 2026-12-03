import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.*;
import javax.imageio.metadata.IIOMetadataNode;
/** Encodes actual native captures, sampled every six simulation ticks at 60 Hz. */
public final class SpikeClip {
    public static void main(String[] args) throws Exception {
        var directory=Path.of(args[0]);
        for(String kind:new String[]{"fighter","mage"}) {
            java.util.List<Path> files;
            try(var stream=Files.list(directory)){files=stream.filter(p->p.getFileName().toString().startsWith("clip-"+kind+"-")).sorted().toList();}
            var writer=ImageIO.getImageWritersByFormatName("gif").next();
            try(var output=ImageIO.createImageOutputStream(directory.resolve(kind+"-native.gif").toFile())){
                writer.setOutput(output);writer.prepareWriteSequence(null);
                for(int i=0;i<files.size();i++) {
                    var frame=new BufferedImage(640,360,BufferedImage.TYPE_INT_RGB);
                    var g=frame.createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                    g.drawImage(ImageIO.read(files.get(i).toFile()),0,0,640,360,null);g.dispose();
                    var metadata=writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromRenderedImage(frame),null);
                    var tree=(IIOMetadataNode)metadata.getAsTree("javax_imageio_gif_image_1.0");
                    ((IIOMetadataNode)tree.getElementsByTagName("GraphicControlExtension").item(0)).setAttribute("delayTime","10");
                    if(i==0){var extensions=new IIOMetadataNode("ApplicationExtensions");var loop=new IIOMetadataNode("ApplicationExtension");loop.setAttribute("applicationID","NETSCAPE");loop.setAttribute("authenticationCode","2.0");loop.setUserObject(new byte[]{1,0,0});extensions.appendChild(loop);tree.appendChild(extensions);}
                    metadata.setFromTree("javax_imageio_gif_image_1.0",tree);
                    writer.writeToSequence(new IIOImage(frame,null,metadata),null);
                }
                writer.endWriteSequence();
                System.out.println(kind+" clip frames="+files.size());
            }finally{writer.dispose();}
        }
    }
}
