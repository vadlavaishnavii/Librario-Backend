package com.librario.controller;

import com.librario.entity.Activity;
import com.librario.service.ActivityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/activities")
@CrossOrigin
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