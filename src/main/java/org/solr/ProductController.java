package org.solr;

import org.apache.solr.common.SolrDocument;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductSolrService service;

    public ProductController(ProductSolrService service) {
        this.service = service;
    }

    @GetMapping("/search")
    public List<SolrDocument> search(@RequestParam String q) throws Exception {
        return service.search(q);
    }

    @PostMapping("/index")
    public void indexProduct(@RequestBody ProductDocument product) throws Exception {
        service.indexProduct(product);
    }
}