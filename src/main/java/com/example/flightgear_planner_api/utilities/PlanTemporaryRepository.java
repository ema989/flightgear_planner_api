package com.example.flightgear_planner_api.utilities;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import com.example.flightgear_planner_api.flightplan.Flightplan;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

@Repository
public final class PlanTemporaryRepository {

    private final Cache<Long, Flightplan> planCache;

    public PlanTemporaryRepository(
            @Value("${app.plan-temp.ttl:30m}") Duration ttl,
            @Value("${app.plan-temp.max-size:1000}") long maxSize) {
        this.planCache = Caffeine.newBuilder()
                .expireAfterWrite(ttl)
                .maximumSize(maxSize)
                .build();
    }

    public void put(Flightplan plan) {
        Objects.requireNonNull(plan, "plan can't be null");
        planCache.put(plan.getPlanId(), plan);
    }

    public Optional<Flightplan> get(long planId) {
        return Optional.ofNullable(planCache.getIfPresent(planId));
    }

    public void evict(long planId) {
        planCache.invalidate(planId);
    }
}
