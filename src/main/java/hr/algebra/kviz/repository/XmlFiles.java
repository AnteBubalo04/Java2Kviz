package hr.algebra.kviz.repository;

import org.w3c.dom.Document;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Zapisivanje DOM dokumenta u XML datoteku (zajedničko za konfiguraciju i poteze). */
final class XmlFiles {

    private XmlFiles() {
    }

    static void write(Document document, Path file) throws IOException {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            Transformer transformer = TransformerFactory.newDefaultInstance().newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            if (document.getDoctype() != null) {
                transformer.setOutputProperty(OutputKeys.DOCTYPE_SYSTEM, document.getDoctype().getSystemId());
            }
            transformer.transform(new DOMSource(document), new StreamResult(file.toFile()));
        } catch (TransformerException e) {
            throw new IOException("XML datoteku nije moguće zapisati: " + file, e);
        }
    }
}
