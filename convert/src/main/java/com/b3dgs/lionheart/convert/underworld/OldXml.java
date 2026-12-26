/*
 * Copyright (C) 2013-2026 Byron 3D Games Studio (www.b3dgs.com) Pierre-Alexandre (contact@b3dgs.com)
 * 
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 * 
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * 
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.b3dgs.lionheart.convert.underworld;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Reads the XML files of the old remake.
 */
public final class OldXml
{
    /**
     * Read a file.
     * 
     * @param file The file.
     * @return Its root.
     * @throws IOException If it cannot be read.
     */
    public static Element read(Path file) throws IOException
    {
        try (InputStream input = Files.newInputStream(file))
        {
            return read(input, file.toString());
        }
    }

    /**
     * Read a file from its bytes.
     * 
     * @param input The bytes.
     * @param name The name of the file, for the refusal.
     * @return Its root.
     * @throws IOException If it cannot be read.
     */
    public static Element read(InputStream input, String name) throws IOException
    {
        try
        {
            final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            return factory.newDocumentBuilder().parse(input).getDocumentElement();
        }
        catch (final ParserConfigurationException | SAXException exception)
        {
            throw new IOException(name + ": " + exception.getMessage(), exception);
        }
    }

    /**
     * Get the elements of a name under an element, at any depth.
     * 
     * @param element The element.
     * @param name The name.
     * @return The elements, in the order of the file.
     */
    public static List<Element> getAll(Element element, String name)
    {
        final NodeList nodes = element.getElementsByTagName(name);
        final List<Element> all = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++)
        {
            all.add((Element) nodes.item(i));
        }
        return all;
    }

    /**
     * Get a number of an element.
     * 
     * @param element The element.
     * @param name The attribute.
     * @return The number, 0 without the attribute.
     */
    public static double getNumber(Element element, String name)
    {
        return element.hasAttribute(name) ? Double.parseDouble(element.getAttribute(name)) : 0.0;
    }

    /**
     * Create the helper, never used.
     */
    private OldXml()
    {
        throw new UnsupportedOperationException();
    }
}
