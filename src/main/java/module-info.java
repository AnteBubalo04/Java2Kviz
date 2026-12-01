module hr.algebra.kviz {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.naming;
    requires java.rmi;
    requires java.xml;
    requires org.slf4j;

    opens hr.algebra.kviz.controller to javafx.fxml;
    exports hr.algebra.kviz;
    // RMI za udaljeno sučelje stvara posrednika (proxy), zato paket chata mora biti izvezen
    exports hr.algebra.kviz.chat;
}
