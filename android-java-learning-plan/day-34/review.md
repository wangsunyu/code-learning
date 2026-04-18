# Day 34 习题讲解与评分标准

## 评分维度（练习 1：读取系统联系人）

| 维度 | 权重 | 说明 |
|------|------|------|
| 权限申请 | 30% | 是否正确申请运行时权限 |
| ContentResolver | 35% | 是否正确查询联系人数据库 |
| 列表展示 | 20% | RecyclerView 是否正确显示 |
| 异常处理 | 15% | 权限拒绝、空数据等情况 |

---

## ContactsActivity.java 参考答案

```java
public class ContactsActivity extends AppCompatActivity {
    private static final int REQUEST_CONTACTS = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts);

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
        } else {
            Toast.makeText(this, "需要联系人权限才能显示列表", Toast.LENGTH_LONG).show();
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

        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(new ContactAdapter(contacts));
    }
}
```

---

## 常见错误提醒

1. **没有在 Manifest 中声明权限**：运行时权限申请会失败。
2. **没有申请运行时权限**：Android 6.0+ 必须动态申请，否则查询返回空 Cursor。
3. **Cursor 没有关闭**：导致内存泄漏。
4. **权限结果判断错误**：requestCode 没有匹配或 grantResults 没有判断。
5. **联系人电话有重复**：一个联系人可能有多个号码，需要去重或使用 GROUP BY。
