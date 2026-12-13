package service;

import annotation.Author;
import model.Identifiable;
import repository.GenericRepository;

import java.util.ArrayList;
import java.util.List;

@Author(name = "Thành viên 4", task = "Chuyển dữ liệu File sang SQL Server")
public class MigrationService {
    private final List<String> logs = new ArrayList<>();

    public <T extends Identifiable<ID>, ID> int copy(String name, GenericRepository<T, ID> from, GenericRepository<T, ID> to) {
        int copied = 0;
        int skipped = 0;
        for (T item : from.findAll()) {
            if (to.existsById(item.getId())) {
                skipped++;
            } else {
                to.insert(item);
                copied++;
            }
        }
        logs.add(String.format("- Bảng %-12s: Đã chuyển %d bản ghi (bỏ qua %d bản ghi trùng mã).", name, copied, skipped));
        return copied;
    }

    public List<String> report() {
        return List.copyOf(logs);
    }
}