package ua.education.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.type.CollectionType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class FileStorage<T> {
    private final Class<T> type;
    private final ObjectMapper jsonMapper;
    private final ObjectMapper yamlMapper;

    public FileStorage(Class<T> type) {
        if (type == null) throw new IllegalArgumentException("Type must not be null");
        this.type = type;
        this.jsonMapper = MapperFactory.jsonMapper();
        this.yamlMapper = MapperFactory.yamlMapper();
    }

    public List<T> load(Path file) throws IOException {
        DataFormat format = DataFormat.fromPath(file);
        ObjectMapper mapper = mapperFor(format);
        CollectionType listType = mapper.getTypeFactory().constructCollectionType(List.class, type);
        return mapper.readValue(file.toFile(), listType);
    }

    public void save(Path file, List<T> items) throws IOException {
        DataFormat format = DataFormat.fromPath(file);
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        mapperFor(format).writerWithDefaultPrettyPrinter().writeValue(file.toFile(), items);
    }

    private ObjectMapper mapperFor(DataFormat format) {
        return format == DataFormat.JSON ? jsonMapper : yamlMapper;
    }

}
