package org.example;

import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public class MyValidator {
    public Validator validator;

    MyValidator(String pathToSchema) {
        SchemaFactory factory = SchemaFactory.newInstance("http://www.w3.org/2001/XMLSchema");
        try {
            var schema = factory.newSchema(new StreamSource(pathToSchema));
            this.validator = schema.newValidator();
        } catch (SAXException e) {
            throw new RuntimeException(e);
        }
    }

    public void validate(String pathToFile) {
        try {
            String cleanXml = readAndCleanXMLFile(pathToFile);

            // Валидируем
            validateXMLString(cleanXml);

            System.out.println("✓ XML успешно валидирован!");
        } catch (SAXException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    private String readAndCleanXMLFile(String filePath) throws IOException {
        byte[] bytes = Files.readAllBytes(Paths.get(filePath));

        // Удаляем BOM если есть
        if (bytes.length >= 3 &&
                bytes[0] == (byte) 0xEF &&
                bytes[1] == (byte) 0xBB &&
                bytes[2] == (byte) 0xBF) {

            System.out.println("Удален BOM из файла");
            bytes = Arrays.copyOfRange(bytes, 3, bytes.length);
        }

        // Конвертируем в строку
        String content = new String(bytes, StandardCharsets.UTF_8);

        // Удаляем невидимые символы в начале
        content = content.replaceFirst("^[\\x00-\\x20]+", "");

        return content;
    }

    private void validateXMLString(String xml)
            throws SAXException, IOException {

        this.validator.validate(new StreamSource(new StringReader(xml)));
    }


}
