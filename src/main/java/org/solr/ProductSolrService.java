package org.solr;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrInputDocument;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductSolrService {

    private final SolrClient solrClient;

    public ProductSolrService(SolrClient solrClient) {
        this.solrClient = solrClient;
    }

    public void indexProduct(ProductDocument product) throws Exception {

        SolrInputDocument doc = new SolrInputDocument();

        doc.addField("id", product.getId());
        doc.addField("name", product.getName());
        doc.addField("price", product.getPrice());

        solrClient.add(doc);
        solrClient.commit();
    }

    public List<SolrDocument> search(String keyword) throws Exception {

        SolrQuery query = new SolrQuery();
        query.setQuery("name:*" + keyword + "*");

        QueryResponse response = solrClient.query(query);

        return response.getResults();
    }
}