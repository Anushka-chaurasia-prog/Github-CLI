package io.github.activity.formatter;

import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

import java.util.List;

public final class EventProcessorRegistry {
    private final List<EventProcessor> processors;
    private final EventProcessor fallbackProcessor;

    public EventProcessorRegistry(List<EventProcessor> processors, EventProcessor fallbackProcessor) {
        this.processors = List.copyOf(processors);
        this.fallbackProcessor = fallbackProcessor;
    }

    public ActivityItem process(ActivityEvent event) {
        return processors.stream()
                .filter(processor -> processor.supports(event.type()))
                .findFirst()
                .orElse(fallbackProcessor)
                .process(event);
    }
}
