module hr.algebra.kviz {
    requires javafx.controls;
    requires javafx.fxml;
    requires static lombok;
    requires java.rmi;
    requires java.naming;
    requires java.logging;
    requires java.xml;

    opens hr.algebra.kviz to javafx.fxml;
    exports hr.algebra.kviz;
    exports hr.algebra.kviz.controller;
    // dopušta FXML loaderu da reflectionom upiše vrijednosti u privatna @FXML polja kontrolera
    opens hr.algebra.kviz.controller to javafx.fxml;
    exports hr.algebra.kviz.rmi;
}
