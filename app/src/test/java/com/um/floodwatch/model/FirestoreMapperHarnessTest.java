package com.um.floodwatch.model;

import static org.junit.Assert.assertEquals;
import com.google.firebase.firestore.util.CustomClassMapper;
import java.util.Map;
import org.junit.Test;

public class FirestoreMapperHarnessTest {
    public static class MapperProbe {
        public String value;
        public MapperProbe() {}
    }

    @Test
    public void sdkMapperRunsOnLocalJvm() {
        Map<String, Object> input = Map.of("value", "synthetic");
        MapperProbe decoded = CustomClassMapper.convertToCustomClass(input, MapperProbe.class, null);
        assertEquals(input, CustomClassMapper.convertToPlainJavaTypes(decoded));
    }
}
