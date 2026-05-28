package doanthijavack;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

public class DatabaseManager {
    
    private static SessionFactory factory;

    static {
        try {
            factory = new Configuration().configure("hibernate.cfg.xml").buildSessionFactory();
        } catch (Throwable ex) {
            System.err.println("❌ Không thể khởi tạo Hibernate SessionFactory!");
            ex.printStackTrace();
        }
    }	

    public static void saveResult(String name, String level, int seconds, String status) {
        if (factory == null) {
            System.err.println("❌ Lỗi: Thao tác cất dữ liệu thất bại do cấu hình Hibernate lỗi.");
            return;
        }

        Session session = factory.openSession();
        Transaction tx = null;

        try {
            tx = session.beginTransaction();

            GameResult result = new GameResult(name, level, seconds, status);

            session.save(result);

            tx.commit();
            System.out.println("🎉 [Hibernate] Ghi nhận thành công kết quả của người chơi: " + name);

        } catch (Exception e) {
            if (tx != null) tx.rollback();
            System.err.println("❌ Có lỗi xảy ra trong phiên làm việc của Hibernate:");
            e.printStackTrace();
        } finally {
            session.close();
        }
    }
}
