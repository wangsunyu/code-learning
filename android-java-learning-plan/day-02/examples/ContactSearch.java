public class ContactSearch {

    public static void main(String[] args) {
        String[] contacts = {
            "Alice,13800138000",
            "Bob,13900139000",
            "Charlie,13700137000",
            "Amy,13600136000"
        };

        String keyword = "Al";
        String[] results = searchContacts(contacts, keyword);

        System.out.println("搜索 \"" + keyword + "\" 的结果：");
        for (String result : results) {
            System.out.println(result);
        }
    }

    // 按姓名关键字搜索通讯录
    public static String[] searchContacts(String[] contacts, String keyword) {
        String[] temp = new String[contacts.length];
        int count = 0;

        String lowerKeyword = keyword.toLowerCase();
        for (String contact : contacts) {
            String name = contact.split(",")[0];
            if (name.toLowerCase().contains(lowerKeyword)) {
                temp[count++] = contact;
            }
        }

        // 裁剪数组到实际大小
        String[] results = new String[count];
        System.arraycopy(temp, 0, results, 0, count);
        return results;
    }
}
