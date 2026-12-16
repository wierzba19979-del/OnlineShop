package service;

import model.Smartphone;
import repository.ProductRepository;

public class SmartphoneService extends ProductService<Smartphone> {
    public SmartphoneService(ProductRepository<Smartphone> repository) { super(repository); }
}
