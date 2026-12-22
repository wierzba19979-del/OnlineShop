package service;

import model.Electronics;
import repository.ProductRepository;

/** Product service for electronics. */
public class ElectronicsService extends ProductService<Electronics> {
    public ElectronicsService(ProductRepository<Electronics> repository) {super(repository);}
}
