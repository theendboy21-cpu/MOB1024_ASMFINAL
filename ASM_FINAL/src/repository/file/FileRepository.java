package repository.file;

import exception.DataAccessException;
import model.Identifiable;
import repository.GenericRepository;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class FileRepository<T extends Identifiable<ID> & Serializable, ID> implements GenericRepository<T, ID> {
    protected final Path file;
    protected final Map<ID, T> data = new LinkedHashMap<>();

    public FileRepository(Path file) {
        this.file = file;
        load();
    }

    @SuppressWarnings("unchecked")
    private void load() {
        if (!Files.exists(file)) return;
        try {
            if (Files.size(file) == 0) return;
            try (ObjectInputStream ois = new ObjectInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
                Map<ID, T> loaded = (Map<ID, T>) ois.readObject();
                if (loaded != null) data.putAll(loaded);
            }
        } catch (Exception e) {
            try {
                Path bak = file.resolveSibling(file.getFileName() + ".bak");
                Files.move(file, bak, StandardCopyOption.REPLACE_EXISTING);
                System.err.println("Cảnh báo: File " + file + " bị hỏng, đã sao lưu sang " + bak);
            } catch (IOException ex) {
                throw new DataAccessException("Không thể xử lý file hỏng: " + file, ex);
            }
        }
    }

    public synchronized void save() {
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            try (ObjectOutputStream oos = new ObjectOutputStream(new BufferedOutputStream(Files.newOutputStream(file)))) {
                oos.writeObject(new LinkedHashMap<>(data));
            }
        } catch (IOException e) {
            throw new DataAccessException("Lỗi ghi file: " + file, e);
        }
    }

    @Override
    public List<T> findAll() { return new ArrayList<>(data.values()); }

    @Override
    public Optional<T> findById(ID id) { return Optional.ofNullable(data.get(id)); }

    @Override
    public boolean existsById(ID id) { return data.containsKey(id); }

    @Override
    public void insert(T entity) {
        data.put(entity.getId(), entity);
        save();
    }

    @Override
    public boolean update(T entity) {
        if (!data.containsKey(entity.getId())) return false;
        data.put(entity.getId(), entity);
        save();
        return true;
    }

    @Override
    public boolean deleteById(ID id) {
        if (data.remove(id) == null) return false;
        save();
        return true;
    }
}