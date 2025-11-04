module lk.ijse.demo {
    requires javafx.controls;
    requires javafx.fxml;
    requires static lombok;


    opens lk.ijse.demo to javafx.fxml;
    exports lk.ijse.demo;
}