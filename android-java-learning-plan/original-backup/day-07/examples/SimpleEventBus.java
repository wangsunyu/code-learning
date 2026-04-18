package com.example.day07;

import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 简化版 EventBus：支持反射订阅与 MAIN/ASYNC/POSTING 线程切换。
 * 用于理解事件总线的核心数据结构、线程模型与生命周期边界。
 */
public class SimpleEventBus {

    private static final SimpleEventBus DEFAULT = new SimpleEventBus();

    private final Map<Class<?>, List<Subscription>> subscriptionsByEventType = new ConcurrentHashMap<>();
    private final Map<Class<?>, Object> stickyEvents = new ConcurrentHashMap<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService asyncExecutor = Executors.newCachedThreadPool();

    public static SimpleEventBus getDefault() {
        return DEFAULT;
    }

    public void register(Object subscriber) {
        Class<?> clazz = subscriber.getClass();
        for (Method method : clazz.getDeclaredMethods()) {
            Subscribe annotation = method.getAnnotation(Subscribe.class);
            if (annotation != null) {
                Class<?>[] parameterTypes = method.getParameterTypes();
                if (parameterTypes.length != 1) {
                    throw new IllegalArgumentException("@Subscribe method must have exactly 1 parameter");
                }
                method.setAccessible(true);
                Class<?> eventType = parameterTypes[0];
                List<Subscription> subscriptions = subscriptionsByEventType.computeIfAbsent(
                        eventType, k -> new CopyOnWriteArrayList<>());
                subscriptions.add(new Subscription(subscriber, method, annotation.threadMode()));
            }
        }

        // 粘性事件补发
        for (Map.Entry<Class<?>, Object> entry : stickyEvents.entrySet()) {
            Class<?> eventType = entry.getKey();
            List<Subscription> subs = subscriptionsByEventType.get(eventType);
            if (subs != null) {
                for (Subscription sub : subs) {
                    if (sub.subscriber == subscriber) {
                        postToSubscription(sub, entry.getValue());
                    }
                }
            }
        }
    }

    public void unregister(Object subscriber) {
        for (List<Subscription> subscriptions : subscriptionsByEventType.values()) {
            subscriptions.removeIf(s -> s.subscriber == subscriber);
        }
    }

    public void post(Object event) {
        List<Class<?>> eventTypes = lookupAllEventTypes(event.getClass());
        for (Class<?> eventType : eventTypes) {
            List<Subscription> subscriptions = subscriptionsByEventType.get(eventType);
            if (subscriptions != null) {
                for (Subscription subscription : subscriptions) {
                    postToSubscription(subscription, event);
                }
            }
        }
    }

    public void postSticky(Object event) {
        synchronized (stickyEvents) {
            stickyEvents.put(event.getClass(), event);
        }
        post(event);
    }

    public void removeStickyEvent(Class<?> eventType) {
        synchronized (stickyEvents) {
            stickyEvents.remove(eventType);
        }
    }

    private List<Class<?>> lookupAllEventTypes(Class<?> eventClass) {
        List<Class<?>> eventTypes = new ArrayList<>();
        Class<?> clazz = eventClass;
        while (clazz != null && clazz != Object.class) {
            eventTypes.add(clazz);
            clazz = clazz.getSuperclass();
        }
        return eventTypes;
    }

    private void postToSubscription(Subscription subscription, Object event) {
        switch (subscription.threadMode) {
            case MAIN:
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    invokeSubscriber(subscription, event);
                } else {
                    mainHandler.post(() -> invokeSubscriber(subscription, event));
                }
                break;
            case ASYNC:
                asyncExecutor.execute(() -> invokeSubscriber(subscription, event));
                break;
            default:
                invokeSubscriber(subscription, event);
        }
    }

    private void invokeSubscriber(Subscription subscription, Object event) {
        try {
            subscription.method.invoke(subscription.subscriber, event);
        } catch (IllegalAccessException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }

    private static class Subscription {
        final Object subscriber;
        final Method method;
        final ThreadMode threadMode;

        Subscription(Object subscriber, Method method, ThreadMode threadMode) {
            this.subscriber = subscriber;
            this.method = method;
            this.threadMode = threadMode;
        }
    }
}
