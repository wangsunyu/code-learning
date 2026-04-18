# day-71 习题参考答案与评分标准

## 评分维度表

| 维度 | 权重 | 说明 |
|------|------|------|
| homeMode 正确实现 | 25% | 按顺序调用子系统方法，输出正确 |
| MusicPlayer 子系统实现 | 25% | 新增子系统类，方法输出正确 |
| 门面方法一致性 | 25% | 四个场景对 MusicPlayer 的处理都正确 |
| 代码规范 | 15% | 命名规范，有适当注释，无编译错误 |
| 测试实现（选做） | 10% | 依赖注入改造 + 至少 2 个测试用例 |

---

## 参考答案：练习 1

### `facade/SmartHomeFacade.java` 新增方法

```java
/**
 * 回家模式：打开窗帘、灯光、空调、电视。
 */
public void homeMode() {
    System.out.println("\n=== 启动回家模式 ===");
    curtain.open();
    light.turnOn();
    light.dim(100);
    ac.turnOn();
    ac.setTemperature(22);
    tv.turnOn();
    tv.setChannel("CCTV-1");
}
```

### `FacadeApp.java` 验证片段

```java
home.homeMode();
```

---

## 参考答案：练习 2

### `subsystem/MusicPlayer.java`

```java
package subsystem;

public class MusicPlayer {
    public void turnOn() {
        System.out.println("[Music] 音乐播放器已打开");
    }

    public void play(String song) {
        System.out.println("[Music] 正在播放: " + song);
    }

    public void turnOff() {
        System.out.println("[Music] 音乐播放器已关闭");
    }
}
```

### 修改 `facade/SmartHomeFacade.java`

```java
public class SmartHomeFacade {
    private final LightController light;
    private final AirConditioner ac;
    private final Television tv;
    private final Curtain curtain;
    private final MusicPlayer music;  // 新增

    public SmartHomeFacade() {
        this.light = new LightController();
        this.ac = new AirConditioner();
        this.tv = new Television();
        this.curtain = new Curtain();
        this.music = new MusicPlayer();  // 新增
    }

    public void movieMode() {
        System.out.println("\n=== 启动观影模式 ===");
        curtain.close();
        light.dim(20);
        tv.turnOn();
        tv.setChannel("Netflix");
        music.turnOff();  // 观影时不放音乐
        ac.turnOn();
        ac.setTemperature(24);
    }

    public void sleepMode() {
        System.out.println("\n=== 启动睡眠模式 ===");
        tv.turnOff();
        music.turnOff();  // 睡眠时关闭音乐
        light.turnOff();
        curtain.close();
        ac.turnOn();
        ac.setTemperature(26);
    }

    public void awayMode() {
        System.out.println("\n=== 启动离家模式 ===");
        tv.turnOff();
        music.turnOff();  // 离家时关闭音乐
        light.turnOff();
        ac.turnOff();
        curtain.open();
    }

    public void homeMode() {
        System.out.println("\n=== 启动回家模式 ===");
        curtain.open();
        light.turnOn();
        light.dim(100);
        ac.turnOn();
        ac.setTemperature(22);
        tv.turnOn();
        tv.setChannel("CCTV-1");
        music.turnOn();           // 回家模式打开音乐
        music.play("轻音乐");
    }

    // getter 方法...
}
```

---

## 参考答案：练习 3（选做）

### 改造后的子系统示例（以 LightController 为例）

```java
package subsystem;

import java.util.ArrayList;
import java.util.List;

public class LightController {
    private final List<String> logs;

    public LightController() {
        this.logs = new ArrayList<>();
    }

    public LightController(List<String> externalLogs) {
        this.logs = externalLogs;
    }

    public void turnOn() {
        logs.add("LIGHT_ON");
    }

    public void turnOff() {
        logs.add("LIGHT_OFF");
    }

    public void dim(int level) {
        logs.add("LIGHT_DIM_" + level);
    }

    public List<String> getLogs() {
        return logs;
    }
}
```

### 依赖注入改造后的门面

```java
package facade;

import subsystem.*;

public class SmartHomeFacade {
    private final LightController light;
    private final AirConditioner ac;
    private final Television tv;
    private final Curtain curtain;
    private final MusicPlayer music;

    public SmartHomeFacade(LightController light, AirConditioner ac,
                           Television tv, Curtain curtain, MusicPlayer music) {
        this.light = light;
        this.ac = ac;
        this.tv = tv;
        this.curtain = curtain;
        this.music = music;
    }

    // 提供一个无参构造，方便普通使用
    public SmartHomeFacade() {
        this(new LightController(), new AirConditioner(),
             new Television(), new Curtain(), new MusicPlayer());
    }

    // ... 场景方法不变
}
```

### 测试代码

```java
import facade.SmartHomeFacade;
import subsystem.*;
import java.util.ArrayList;
import java.util.List;

public class SmartHomeFacadeTest {

    public static void main(String[] args) {
        testMovieMode();
        testAwayMode();
    }

    static void testMovieMode() {
        List<String> lightLogs = new ArrayList<>();
        List<String> tvLogs = new ArrayList<>();
        List<String> curtainLogs = new ArrayList<>();

        LightController light = new LightController(lightLogs);
        Television tv = new Television(tvLogs);
        Curtain curtain = new Curtain(curtainLogs);

        SmartHomeFacade facade = new SmartHomeFacade(
            light, new AirConditioner(), tv, curtain, new MusicPlayer()
        );

        facade.movieMode();

        boolean pass = lightLogs.contains("LIGHT_DIM_20")
                    && tvLogs.contains("TV_ON")
                    && curtainLogs.contains("CURTAIN_CLOSE");

        System.out.println("测试 movieMode: " + (pass ? "通过" : "失败"));
    }

    static void testAwayMode() {
        List<String> lightLogs = new ArrayList<>();
        List<String> tvLogs = new ArrayList<>();
        List<String> acLogs = new ArrayList<>();

        LightController light = new LightController(lightLogs);
        Television tv = new Television(tvLogs);
        AirConditioner ac = new AirConditioner(acLogs);

        SmartHomeFacade facade = new SmartHomeFacade(
            light, ac, tv, new Curtain(), new MusicPlayer()
        );

        facade.awayMode();

        boolean pass = lightLogs.contains("LIGHT_OFF")
                    && tvLogs.contains("TV_OFF")
                    && acLogs.contains("AC_OFF");

        System.out.println("测试 awayMode: " + (pass ? "通过" : "失败"));
    }
}
```

---

## 常见错误提醒

1. **新增子系统后，忘记在已有场景方法中处理它**
   - 错误现象：`sleepMode()` 没有关闭音乐播放器，导致睡眠时还在放音乐。
   - 原因：门面模式的维护成本——新增子系统时，必须检查所有门面方法，确保各场景下的子系统状态一致。

2. **在门面方法里写了业务判断逻辑**
   - 错误现象：`homeMode()` 里判断"如果是晚上才开灯"。
   - 原因：门面只负责"调用子系统"，业务判断（如时间判断）应该由调用方传入参数或在外部处理。

3. **测试时直接断言 System.out 的输出**
   - 错误现象：用 `System.setOut()` 捕获输出，然后字符串匹配。
   - 原因：这种测试脆弱，输出格式一改就失败。应该测试"子系统是否被正确调用"（如方法调用顺序、参数），而不是测试输出字符串。

4. **门面类持有子系统的具体类引用，而不是接口**
   - 如果子系统有接口（如 `ILightController`），门面应该持有接口引用，方便测试时注入 Mock。
   - 本示例为了简化没有定义接口，实际项目中建议子系统也面向接口编程。
