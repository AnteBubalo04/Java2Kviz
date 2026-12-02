module hr.algebra.kviz {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.naming;
    requires java.rmi;
    requires java.xml;
    requires org.slf4j;

    opens hr.algebra.kviz.controller to javafx.fxml;
    exports hr.algebra.kviz;
    // RMI za udaljena sučelja stvara posrednika (proxy), zato paket rmi mora biti izvezen
    exports hr.algebra.kviz.rmi;
}
