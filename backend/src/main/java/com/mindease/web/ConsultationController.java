package com.mindease.web;

import com.mindease.domain.ConsultationStatus;
import com.mindease.domain.User;
import com.mindease.security.CurrentUser;
import com.mindease.service.BookingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/consultations")
public class ConsultationController {
    private final BookingService booking;
    private final CurrentUser current;

    public ConsultationController(BookingService booking, CurrentUser current) {
        this.booking = booking;
        this.current = current;
    }

    public record BookIn(@NotNull Long slotId, @Size(max = 2000) String reason, boolean shareHistory,
                         Long fromCheckInId, Boolean useAllowance) {}

    public record StatusIn(@NotNull ConsultationStatus status) {}

    public record NoteIn(@NotBlank @Size(max = 10000) String content) {}

    @PostMapping
    @Transactional
    public Map<String, Object> book(@Valid @RequestBody BookIn in) {
        User u = current.get();
        return Views.consultation(booking.book(u, in.slotId(), in.reason(), in.shareHistory(), in.fromCheckInId(),
                in.useAllowance() == null || in.useAllowance()), u);
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<Map<String, Object>> list() {
        User u = current.get();
        return booking.listFor(u).stream().map(c -> Views.consultation(c, u)).toList();
    }

    @PatchMapping("/{id}/status")
    @Transactional
    public Map<String, Object> status(@PathVariable long id, @Valid @RequestBody StatusIn in) {
        User u = current.get();
        return Views.consultation(booking.changeStatus(u, id, in.status()), u);
    }

    @PostMapping("/{id}/notes")
    @Transactional
    public Map<String, Object> note(@PathVariable long id, @Valid @RequestBody NoteIn in) {
        User u = current.get();
        return Views.consultation(booking.addNote(u, id, in.content()), u);
    }

    @GetMapping("/allowance")
    public BookingService.AllowanceStatus allowance() {
        return booking.allowanceFor(current.get());
    }
}
