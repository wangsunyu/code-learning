# Day 34：ContentProvider 与跨应用数据共享

## 学习目标

1. 理解 ContentProvider 的基本概念和用途。
2. 掌握通过 ContentResolver 读取系统数据（如联系人）。
3. 了解权限申请的必要性。

## 前置知识

- Day 33 的内容。

---

## 1. ContentProvider 的作用

ContentProvider 用于**在不同应用之间共享数据**。Android 系统提供了许多内置的 ContentProvider：
- 联系人（ContactsContract）
- 媒体库（MediaStore）
- 通话记录（CallLog）
- 日历（CalendarContract）

---

## 2. 读取系统联系人

### 2.1 申请权限

在 `AndroidManifest.xml` 中声明：

```xml
<uses-permission android:name="android.permission.READ_CONTACTS" />
```

Android 6.0+ 需要运行时权限：

```java
if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
        != PackageManager.PERMISSION_GRANTED) {
    ActivityCompat.requestPermissions(this,
        new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_CODE);
}
```

### 2.2 查询联系人

```java
public List<Contact> readContacts() {
    List<Contact> contacts = new ArrayList<>();

    Cursor cursor = getContentResolver().query(
        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        null, null, null, null
    );

    if (cursor != null) {
        while (cursor.moveToNext()) {
            String name = cursor.getString(cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
            String number = cursor.getString(cursor.getColumnIndexOrThrow(
                ContactsContract.CommonDataKinds.Phone.NUMBER));
            contacts.add(new Contact(name, number));
        }
        cursor.close();
    }
    return contacts;
}
```

---

## 3. ContentProvider URI

ContentProvider 通过 URI 标识数据：

```
content://com.android.contacts/contacts       - 所有联系人
content://media/external/images/media         - 外部存储图片
content://media/external/audio/media          - 外部存储音频
content://media/external/video/media          - 外部存储视频
```

---

## 4. 完整示例：读取系统联系人并展示

文件路径：`examples/ReadContacts/`（完整 Android 项目）

```java
public class ContactsActivity extends AppCompatActivity {

    private static final int REQUEST_CONTACTS = 100;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts);

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else {
            ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_CONTACTS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CONTACTS && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        }
    }

    private void loadContacts() {
        List<Contact> contacts = new ArrayList<>();
        Cursor cursor = getContentResolver().query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            null, null, null, null);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME));
                String number = cursor.getString(cursor.getColumnIndexOrThrow(
                    ContactsContract.CommonDataKinds.Phone.NUMBER));
                contacts.add(new Contact(name, number));
            }
            cursor.close();
        }

        recyclerView.setAdapter(new ContactAdapter(contacts));
    }
}
```

---

## 5. 常见坑点

1. **没有申请运行时权限**：Android 6.0+ 需要动态申请权限，否则查询返回空 Cursor。
2. **Cursor 没有关闭**：导致内存泄漏。
3. **权限被拒绝后没有处理**：应给用户提示或提供替代方案。
4. **在 UI 线程查询大量数据**：联系人很多时会卡顿，应放到子线程。
5. **没有处理 getColumnIndex 返回 -1**：列名拼写错误时会崩溃。

---

## 6. 今日作业

见 `exercises.md`。
