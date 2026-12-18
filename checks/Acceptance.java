import com.example.obuv.db.*;
import com.example.obuv.model.*;
import com.example.obuv.ui.Session;
import com.example.obuv.logic.PricingService;
import java.math.*;
import java.util.*;
import java.time.*;
import java.sql.SQLException;

public class Acceptance {
    static CartItem item(int id,int n){return new CartItem(id,"X","Y","40",n,BigDecimal.TEN);}
    interface Action { void run() throws Exception; }
    static void denied(Action a) throws Exception {
        try {a.run(); throw new AssertionError("Operation unexpectedly permitted");}
        catch(SQLException expected) { System.out.println("Denied: "+expected.getMessage()); }
    }
    public static void main(String[] args)throws Exception {
        if(!"jdbc:postgresql://127.0.0.1:58463/postgres".equals(System.getenv("CHUDO_DB_URL"))
                || !"tester".equals(System.getenv("CHUDO_DB_USER")) || !Acceptance.class.desiredAssertionStatus())
            throw new IllegalStateException("Use -ea and the disposable test cluster only");
        var d=new OrderDao();
        var users=new UserDao();
        var client=users.findByLogin("client1").orElseThrow();
        var admin=users.findByLogin("admin").orElseThrow();
        var manager=users.findByLogin("manager").orElseThrow();
        assert users.findByLogin("nonexistent_user_888").isEmpty();
        Session.signInAsGuest();
        assert !Session.isAuthorized() && !Session.canManageOrders();
        assert PricingService.isLowStock(3) && !PricingService.isLowStock(4);
        var catalog=new ProductDao();
        var models=catalog.findAll(LocalDate.now());
        System.out.println("Products: "+models.size());
        for(var m:models) assert m.getTotalQuantity()==catalog.findSizes(m.getProductId()).stream().mapToInt(SizeStock::quantity).sum();
        denied(()->d.findOrders());
        denied(()->d.createOrder(client.userId(),LocalDate.now(),List.of(item(1,1))));
        Session.signIn(client);
        denied(()->d.findOrders());
        int a=1;while(d.available(a)<3)a++;
        int b=a+1;while(d.available(b)<1)b++;
        int q=d.available(a),r=d.available(b);
        Session.addToCart(item(a,1));Session.addToCart(item(a,1));
        assert Session.cartPairs()==2 && Session.cart().size()==1;
        Session.cart().get(0).addQuantity(-1);
        assert Session.cartPairs()==1;
        try{d.createOrder(client.userId(),LocalDate.now(),List.of(item(a,1),item(b,r+1)));throw new Error();}catch(StockException ok){}
        assert d.available(a)==q;
        int id=d.createOrder(client.userId(),LocalDate.now(),List.of(item(a,1)));
        assert d.available(a)==q-1;
        Session.signIn(manager);
        assert Session.cart().isEmpty();
        assert d.findOrders().stream().anyMatch(x->x.orderId()==id);
        var old=d.findLines(id).get(0);
        denied(()->d.updateOrderDate(id,LocalDate.now()));
        denied(()->d.deleteLine(id,old.orderItemId()));
        denied(()->d.saveLine(id,old,item(old.stockItemId(),2)));
        Session.signIn(admin);
        d.updateOrderDate(id,LocalDate.now().minusDays(1));
        assert d.findById(id).orElseThrow().orderDate().equals(LocalDate.now().minusDays(1));
        try{d.saveLine(id,old,item(b,r+1));throw new Error();}catch(StockException ok){}
        assert d.available(a)==q-1 && d.findLines(id).get(0).equals(old);
        d.saveLine(id,old,item(a,2));
        assert d.available(a)==q-2;
        d.saveLine(id,d.findLines(id).get(0),item(b,1));
        assert d.available(a)==q && d.available(b)==r-1;
        d.saveLine(id,null,item(a,1));
        assert d.findById(id).orElseThrow().total().intValueExact()==20;
        denied(()->d.deleteOrder(id,d.findLines(id).get(0).orderItemId()));
        d.deleteLine(id,d.findLines(id).get(1).orderItemId());
        assert d.available(a)==q && d.findLines(id).size()==1;
        Session.signIn(manager);
        var start=new java.util.concurrent.CountDownLatch(1);
        Runnable del=()->{try{start.await();d.deleteOrder(id);}catch(Exception e){System.out.println(e.getMessage());}};
        Thread t=new Thread(del);t.start();start.countDown();del.run();t.join();
        assert d.available(b)==r && d.findById(id).isEmpty();
        System.out.println("PASS");
    }
}
