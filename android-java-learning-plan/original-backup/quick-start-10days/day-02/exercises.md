# 第二天课后练习

## 练习 1：继承链执行顺序
给定以下类，实例化 `new C()` 时输出顺序是什么？
```java
class A {
    static { System.out.print("1"); }
    { System.out.print("2"); }
    A() { System.out.print("3"); }
}
class B extends A {
    static { System.out.print("4"); }
    { System.out.print("5"); }
    B() { System.out.print("6"); }
}
class C extends B {
    static { System.out.print("7"); }
    { System.out.print("8"); }
    C() { System.out.print("9"); }
}
```

## 练习 2：多态与重写
设计一个图形系统：`Shape` 为抽象类，有 `abstract double area()`。子类 `Rectangle`、`Circle`、`Triangle` 分别实现面积计算。编写一个 `printTotalArea(List<Shape> shapes)` 方法，利用多态计算总面积。

## 练习 3：接口设计
定义两个接口 `Flyable`（`fly()`）和 `Swimmable`（`swim()`）。设计一个 `Duck` 类同时实现两者。再设计一个 `Airplane` 只实现 `Flyable`。说明为什么用接口而非抽象类。

## 练习 4：equals 与 hashCode
为 `Book` 类（字段：`isbn`、`title`、`author`）正确重写 `equals()` 和 `hashCode()`，要求两本书只要 `isbn` 相同就视为同一本书。将其放入 `HashSet` 中验证去重效果。

## 练习 5：内存泄漏场景分析
以下 Handler 写法有什么问题？如何修复？
```java
public class MainActivity extends Activity {
    private Handler handler = new Handler() {
        @Override public void handleMessage(Message msg) {
            // 更新 UI
        }
    };
}
```
