package service;

import model.Smartphone;
import repository.ProductRepository;

/** Product service for smartphone. */
public class SmartphoneService extends ProductService<Smartphone> {
    public SmartphoneService(ProductRepository<Smartphone> repository) { super(repository); }
}
