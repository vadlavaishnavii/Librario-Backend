package com.librario.service;

import com.librario.entity.Book;
import com.librario.exception.BadRequestException;
import com.librario.exception.ResourceNotFoundException;
import com.librario.repository.BookRepository;
import com.librario.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BookService {

    @Autowired private BookRepository bookRepository;
    @Autowired private ActivityService activityService;
    @Autowired private CategoryRepository categoryRepository;

    public Book addBook(Book book) {
        activityService.logActivity("Added", book.getTitle(), "Librarian");
        if (book.getTotalCopies() <= 0) book.setTotalCopies(1);
        if (book.getAvailableCopies() <= 0) book.setAvailableCopies(book.getTotalCopies());
        return bookRepository.save(book);
    }

    public List<Book> getAllBooks() { return bookRepository.findAll(); }

    public Book getBookById(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + id));
    }

    public Book saveBook(Book book) {
        if (!book.isAvailable()) {
            book.setBorrowedAt(LocalDateTime.now());
            activityService.logActivity("Borrowed", book.getTitle(), "Member");
        } else {
            book.setBorrowedAt(null);
            activityService.logActivity("Returned", book.getTitle(), "Member");
        }
        return bookRepository.save(book);
    }

    public Book updateBook(Long id, Book updatedBook) {
        Book book = getBookById(id);
        if (updatedBook.getTitle() != null) book.setTitle(updatedBook.getTitle());
        if (updatedBook.getAuthor() != null) book.setAuthor(updatedBook.getAuthor());
        if (updatedBook.getGenre() != null) book.setGenre(updatedBook.getGenre());
        if (updatedBook.getPublisher() != null) book.setPublisher(updatedBook.getPublisher());
        if (updatedBook.getIsbn() != null) book.setIsbn(updatedBook.getIsbn());
        if (updatedBook.getCategory() != null) book.setCategory(updatedBook.getCategory());
        if (updatedBook.getTotalCopies() > 0) book.setTotalCopies(updatedBook.getTotalCopies());
        return bookRepository.save(book);
    }

    public void deleteBook(Long id) {
        Book book = getBookById(id);
        activityService.logActivity("Deleted", book.getTitle(), "Librarian");
        bookRepository.deleteById(id);
    }

    public List<Book> searchBooks(String title, String author,
                                  String genre, String category) {
        return bookRepository.searchBooks(title, author, genre, category);
    }

    public void decreaseAvailableCopies(Long bookId) {
        Book book = getBookById(bookId);
        if (book.getAvailableCopies() <= 0)
            throw new BadRequestException("No available copies for: " + book.getTitle());
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        book.setBorrowedAt(LocalDateTime.now());
        activityService.logActivity("Borrowed", book.getTitle(), "Member"); // ← add this
        bookRepository.save(book);
    }

    public void increaseAvailableCopies(Long bookId) {
        Book book = getBookById(bookId);
        book.setAvailableCopies(Math.min(book.getTotalCopies(), book.getAvailableCopies() + 1));
        activityService.logActivity("Returned", book.getTitle(), "Member"); // ← add this
        bookRepository.save(book);
    }

    public void markDamaged(Long id, boolean damaged) {
        Book book = getBookById(id);
        book.setDamaged(damaged);
        bookRepository.save(book);
    }

    public long countLowStockBooks(int threshold) {
        return bookRepository.countLowStockBooks(threshold);
    }

    public Map<String, Long> getWeeklyIssues() {
        Map<String, Long> result = new LinkedHashMap<>();
        String[] days = {"MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY","SUNDAY"};
        LocalDate monday = LocalDate.now().with(DayOfWeek.MONDAY);
        for (int i = 0; i < 7; i++) {
            LocalDate day = monday.plusDays(i);
            long count = bookRepository.findAll().stream()
                    .filter(b -> b.getBorrowedAt() != null &&
                            b.getBorrowedAt().toLocalDate().equals(day))
                    .count();
            result.put(days[i], count);
        }
        return result;
    }
}