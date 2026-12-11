package com.librario.controller;

import com.librario.entity.Activity;
import com.librario.service.ActivityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
@RequestMapping("/api/activities")
public class ActivityController {

    @Autowired private ActivityService activityService;

    @GetMapping("/recent")
    public List<Activity> getRecentActivities() {
        return activityService.getRecentActivities();
    }

    @GetMapping("/all")
    public List<Activity> getAllActivities() {
        return activityService.getAllActivities();
    }
}