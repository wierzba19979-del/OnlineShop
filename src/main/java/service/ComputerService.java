package service;

import model.Computer;
import repository.ProductRepository;

/** Product service for computer. */
public class ComputerService extends ProductService<Computer> {
    public ComputerService(ProductRepository<Computer> repository) { super(repository); }
}
