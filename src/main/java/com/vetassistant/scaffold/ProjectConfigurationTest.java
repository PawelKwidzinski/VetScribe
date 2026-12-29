package com.vetassistant.scaffold;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

class ProjectConfigurationTest {
    private Document pom;

    @BeforeEach
    void loadPom() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(false);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        pom = factory.newDocumentBuilder().parse(Path.of("pom.xml").toFile());
    }

    @Test
    void shouldUseRequiredSpringBootJavaAndMavenVersions() throws Exception {
        // AC-1: Spring Boot 4.0.9, Java 25 LTS and Maven 3.9+ are enforced.
        assertThat(value("/project/parent/version")).isEqualTo("4.0.9");
        assertThat(value("/project/properties/java.version")).isEqualTo("25");
        assertThat(
                        value(
                                "//plugin[artifactId='maven-enforcer-plugin']"
                                        + "//requireMavenVersion/version"))
                .isEqualTo("[3.9.0,)");
        assertThat(
                        value(
                                "//plugin[artifactId='maven-enforcer-plugin']"
                                        + "//requireJavaVersion/version"))
                .isEqualTo("[25,)");
    }

    @Test
    void shouldConfigureLombokAndJteVersions() throws Exception {
        // AC-2: Lombok 1.18.46 and JTE 3.2.4 are configured consistently.
        assertThat(value("/project/properties/lombok.version")).isEqualTo("1.18.46");
        assertThat(value("//dependency[artifactId='lombok']/version"))
                .isEqualTo("${lombok.version}");
        assertThat(value("/project/properties/jte.version")).isEqualTo("3.2.4");
        assertThat(value("//dependency[artifactId='jte']/version")).isEqualTo("${jte.version}");
        assertThat(value("//plugin[artifactId='jte-maven-plugin']/version"))
                .isEqualTo("${jte.version}");
    }

    @Test
    void shouldConfigureSpotlessAndCheckstyle() throws Exception {
        // AC-4: formatting and static analysis are part of the Maven build.
        assertThat(value("//plugin[artifactId='spotless-maven-plugin']/artifactId"))
                .isEqualTo("spotless-maven-plugin");
        assertThat(value("//plugin[artifactId='maven-checkstyle-plugin']/artifactId"))
                .isEqualTo("maven-checkstyle-plugin");
    }

    private String value(String expression) throws Exception {
        Node node =
                (Node)
                        XPathFactory.newInstance()
                                .newXPath()
                                .evaluate(expression, pom, XPathConstants.NODE);
        return node == null ? "" : node.getTextContent().trim();
    }
}
