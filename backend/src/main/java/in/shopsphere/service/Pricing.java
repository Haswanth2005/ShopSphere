package in.shopsphere.service;

import in.shopsphere.dto.Cart.*;
import java.util.List;

public interface Pricing {
  Quote calculate(List<Item> items, String code, String delivery, boolean lock);
}
