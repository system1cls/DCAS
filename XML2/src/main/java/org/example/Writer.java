package org.example;

import org.example.entity.Gender;
import org.example.entity.PersonInfo;

import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Writer {
    static Set<String> idSet = new HashSet<>();
    static List<String> strangeId = new ArrayList<>();

    public static void writeToFile(File file, Set<PersonInfo> info) {
        try {
            XMLOutputFactory factory = XMLOutputFactory.newInstance();

            XMLStreamWriter writer = factory.createXMLStreamWriter(
                    new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)
            );
            writer.writeStartDocument();
            writer.writeCharacters("\n");

            writer.writeStartElement("people");
            writer.writeAttribute("cnt", Integer.toString(info.size()));
            for (PersonInfo person : info) {
                writePerson(writer, person);
            }
            writer.writeCharacters("\n");
            writer.writeEndElement();
            writer.writeEndDocument();
            writer.close();
        } catch (XMLStreamException | IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void writePerson(XMLStreamWriter writer, PersonInfo info) throws XMLStreamException {
        if (info.id != null) {
            if (idSet.contains(info.id)) {
                strangeId.add(info.id);
                return;
            }
            else {
                idSet.add(info.id);
            }
        }
        writer.writeCharacters("\n\t");
        writer.writeStartElement("person");
        if (info.id != null) {
            writer.writeAttribute("id", info.id);
        }
        if (info.fname != null) {
            writeElem(writer, "firstname", info.fname);
        }
        if (info.lname != null) {
            writeElem(writer, "lastname", info.lname);
        }
        writeGender(writer, info);

        writeSpouse(writer, info);
        writeChildren(writer, info);
        writeSiblings(writer, info);
        writeParents(writer, info);

        writer.writeCharacters("\n\t");
        writer.writeEndElement();
    }

    private static void writeElem(XMLStreamWriter writer, String elemName, String value) throws XMLStreamException {
        writer.writeCharacters("\n\t\t");
        writer.writeStartElement(elemName);
        writer.writeCharacters(value);
        writer.writeEndElement();
    }

    private static void writeGender(XMLStreamWriter writer, PersonInfo info) throws XMLStreamException {
        switch(info.gender) {
            case F -> writeElem(writer, "gender", "female");
            case M -> writeElem(writer, "gender", "male");
            case U -> {}
        }
    }


    private static void writeSpouse(XMLStreamWriter writer, PersonInfo info) throws XMLStreamException {
        if (checkForIdentification(info.spouseInfo)) {
            String identification = getIdentification(info.spouseInfo);

            Gender spouseGender = info.spouseInfo.gender;
            switch (spouseGender) {
                case F -> writeElem(writer, "wife", identification);
                case M -> writeElem(writer, "husband", identification);
                case U -> writeElem(writer, "spouse", identification);
            }

        }
    }


    private static void writeParents(XMLStreamWriter writer, PersonInfo info) throws XMLStreamException {
        List<PersonInfo> mothers = new ArrayList<>();
        List<PersonInfo> fathers = new ArrayList<>();
        List<PersonInfo> other = new ArrayList<>();
        for (PersonInfo parent : info.parentsSet) {
            if (checkForIdentification(parent)) {

                Gender parentGender = parent.gender;
                switch (parentGender) {
                    case F -> mothers.add(parent);
                    case M -> fathers.add(parent);
                    case U -> other.add(parent);
                }
            }
        }
        writeArray(writer, mothers, "mother");
        writeArray(writer, fathers, "father");
        writeArray(writer, other, "parent");
    }

    private static void writeSiblings(XMLStreamWriter writer, PersonInfo info) throws XMLStreamException {
        List<PersonInfo> sisters = new ArrayList<>();
        List<PersonInfo> brothers = new ArrayList<>();
        List<PersonInfo> other = new ArrayList<>();
        for (PersonInfo sibling : info.siblingsSet) {
            if (checkForIdentification(sibling)) {

                Gender parentGender = sibling.gender;
                switch (parentGender) {
                    case F -> sisters.add(sibling);
                    case M -> brothers.add(sibling);
                    case U -> other.add(sibling);
                }
            }
        }

        writeArray(writer, sisters, "sister");
        writeArray(writer, brothers, "brother");
        writeArray(writer, other, "sibling");
    }

    private static void writeChildren(XMLStreamWriter writer, PersonInfo info) throws XMLStreamException {
        List<PersonInfo> daughters = new ArrayList<>();
        List<PersonInfo> sons = new ArrayList<>();
        List<PersonInfo> other = new ArrayList<>();
        for (PersonInfo child : info.childrenSet) {
            if (checkForIdentification(child)) {


                Gender parentGender = child.gender;
                switch (parentGender) {
                    case F -> daughters.add(child);
                    case M -> sons.add(child);
                    case U -> other.add(child);
                }
            }
        }

        writeArray(writer, daughters, "daughter");
        writeArray(writer, sons, "son");
        writeArray(writer, other, "child");
    }


    private static boolean checkForIdentification(PersonInfo info) {
        return info!= null && (info.getFullname() != null || info.id != null);
    }

    private static String getIdentification(PersonInfo info) {
        return info.getFullname() != null ? info.getFullname() : info.id;
    }

    private static void writeArray(XMLStreamWriter writer, List<PersonInfo> infos, String elemName) throws XMLStreamException {
        for (var childInfo : infos) {
            String identification = getIdentification(childInfo);
            writeElem(writer, elemName, identification);
        }
    }
}
