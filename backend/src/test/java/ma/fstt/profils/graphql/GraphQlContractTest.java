package ma.fstt.profils.graphql;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.language.FieldDefinition;
import graphql.language.ObjectTypeDefinition;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.TypeDefinitionRegistry;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;

/**
 * Contract between schema.graphqls and the controller, checked without starting the server: every
 * field of Query and Mutation has a mapped method and vice versa, and the schema never exposes a
 * password field.
 */
class GraphQlContractTest {

    private static TypeDefinitionRegistry registre;

    @BeforeAll
    static void chargerSchema() throws Exception {
        try (InputStream in = GraphQlContractTest.class.getResourceAsStream("/graphql/schema.graphqls")) {
            assertThat(in).as("schema.graphqls est sur le classpath").isNotNull();
            registre = new SchemaParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    private static Set<String> champs(String type) {
        ObjectTypeDefinition definition = registre.getType(type, ObjectTypeDefinition.class).orElseThrow();
        Set<String> noms = new TreeSet<>();
        for (FieldDefinition champ : definition.getFieldDefinitions()) {
            noms.add(champ.getName());
        }
        return noms;
    }

    private static Set<String> methodes(Class<? extends java.lang.annotation.Annotation> annotation) {
        Set<String> noms = new TreeSet<>();
        for (Method m : UtilisateurGraphQlController.class.getDeclaredMethods()) {
            if (m.isAnnotationPresent(annotation)) {
                noms.add(m.getName());
            }
        }
        return noms;
    }

    @Test
    void chaqueRequeteDuSchemaADeuxCotes() {
        assertThat(methodes(QueryMapping.class)).isEqualTo(champs("Query"));
    }

    @Test
    void chaqueMutationDuSchemaADeuxCotes() {
        assertThat(methodes(MutationMapping.class)).isEqualTo(champs("Mutation"));
    }

    @Test
    void leSchemaNExposeAucunChampMotDePasseEnSortie() {
        assertThat(champs("Utilisateur")).doesNotContain("motDePasse", "password", "hash");
    }
}
