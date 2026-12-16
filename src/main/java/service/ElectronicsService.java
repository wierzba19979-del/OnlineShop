package service;

import model.Electronics;
import repository.ProductRepository;

public class ElectronicsService extends ProductService<Electronics> {
    public ElectronicsService(ProductRepository<Electronics> repository) {super(repository);}
}
