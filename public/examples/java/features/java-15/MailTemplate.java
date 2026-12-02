public class MailTemplate {
    public static void main(String[] args) {
        String template = """
                Dear %s,

                Your order: %s
                Total: %d
                """;
        String mail = template.formatted("Mei", "tea", 12);
        System.out.print(mail);
    }
}
