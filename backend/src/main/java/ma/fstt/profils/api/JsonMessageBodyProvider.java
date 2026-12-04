package ma.fstt.profils.api;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.MultivaluedMap;
import jakarta.ws.rs.core.StreamingOutput;
import jakarta.ws.rs.ext.MessageBodyReader;
import jakarta.ws.rs.ext.MessageBodyWriter;
import jakarta.ws.rs.ext.Provider;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Type;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

/**
 * JSON reader/writer for Jersey, built directly on the JsonMapper that Spring Boot already
 * configures (Jackson 3). One mapper, one set of JSON rules for the whole application, and no
 * dependency on a Jersey-specific Jackson module.
 */
@Provider
public class JsonMessageBodyProvider implements MessageBodyReader<Object>, MessageBodyWriter<Object> {

    private final JsonMapper mapper;

    public JsonMessageBodyProvider(JsonMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public boolean isReadable(Class<?> type, Type genericType, Annotation[] annotations, MediaType mediaType) {
        return estJson(mediaType) && !reserve(type);
    }

    @Override
    public Object readFrom(Class<Object> type, Type genericType, Annotation[] annotations, MediaType mediaType,
                           MultivaluedMap<String, String> httpHeaders, InputStream entityStream)
            throws IOException, WebApplicationException {
        try {
            JavaType cible = mapper.constructType(genericType);
            return mapper.readValue(entityStream, cible);
        } catch (RuntimeException e) {
            // Malformed JSON or wrong shape: the client's fault, and nothing internal in the message.
            throw new BadRequestException("Corps JSON invalide");
        }
    }

    @Override
    public boolean isWriteable(Class<?> type, Type genericType, Annotation[] annotations, MediaType mediaType) {
        return estJson(mediaType) && !reserve(type);
    }

    @Override
    public void writeTo(Object objet, Class<?> type, Type genericType, Annotation[] annotations,
                        MediaType mediaType, MultivaluedMap<String, Object> httpHeaders, OutputStream entityStream)
            throws IOException, WebApplicationException {
        entityStream.write(mapper.writeValueAsBytes(objet));
    }

    private static boolean estJson(MediaType mediaType) {
        return mediaType != null && mediaType.isCompatible(MediaType.APPLICATION_JSON_TYPE);
    }

    /** Types that Jersey already knows how to stream as is: we leave them alone. */
    private static boolean reserve(Class<?> type) {
        return String.class.equals(type) || byte[].class.equals(type) || InputStream.class.isAssignableFrom(type)
                || File.class.equals(type) || StreamingOutput.class.isAssignableFrom(type);
    }
}
