package service;

import model.Computer;
import repository.ProductRepository;

public class ComputerService extends ProductService<Computer> {
    public ComputerService(ProductRepository<Computer> repository) { super(repository); }
}
