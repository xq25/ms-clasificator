package backend.msclasificator.shared.application;

import java.util.List;
import java.util.function.Function;

public record PageResult<T>(List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {

    // Misma semántica que Page.isEmpty() de Spring: la página actual no tiene contenido
    public boolean isEmpty() {
        return content.isEmpty();
    }

    // Página vacía: listados de un actor sin acceso a esos datos (ADR-014)
    public static <T> PageResult<T> empty(PageQuery query) {
        return new PageResult<>(List.of(), query.page(), query.size(), 0, 0, true);
    }

    public <R> PageResult<R> map(Function<? super T, ? extends R> mapper) {
        List<R> mapped = content.stream().<R>map(mapper).toList();
        return new PageResult<>(mapped, page, size, totalElements, totalPages, last);
    }
}
