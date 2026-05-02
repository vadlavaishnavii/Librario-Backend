package com.librario.service;

import com.librario.entity.Activity;
import com.librario.repository.ActivityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ActivityService {

    @Autowired
    private ActivityRepository activityRepository;

    public void logActivity(String action, String bookTitle, String memberName) {
        Activity activity = new Activity();
        activity.setAction(action);
        activity.setBookTitle(bookTitle);
        activity.setMemberName(memberName);
        activity.setTimestamp(LocalDateTime.now());
        activityRepository.save(activity);
    }

    public List<Activity> getRecentActivities() {
        return activityRepository.findTop5ByOrderByTimestampDesc();
    }

    public List<Activity> getAllActivities() {
        return activityRepository.findAll();
    }
}