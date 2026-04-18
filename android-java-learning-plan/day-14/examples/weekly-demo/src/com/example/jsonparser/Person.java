package com.example.jsonparser;

public class Person {
    private String name;
    private int age;
    private String email;

    public Person() {
    }

    @Override
    public String toString() {
        return "Person{name='" + name + "', age=" + age + "}";
    }
}
