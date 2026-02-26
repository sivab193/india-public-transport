package com.transport.india.controller;

import com.transport.india.dto.SubscriptionRequest;
import com.transport.india.model.Subscription;
import com.transport.india.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/subscriptions")
@RequiredArgsConstructor
public class SubscriptionController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<Subscription> createSubscription(
            @Valid @RequestBody SubscriptionRequest request) {
        Subscription sub = userService.createSubscription(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(sub);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<Subscription>> getSubscriptions(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.getSubscriptions(userId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSubscription(@PathVariable Long id) {
        userService.deleteSubscription(id);
        return ResponseEntity.noContent().build();
    }
}
