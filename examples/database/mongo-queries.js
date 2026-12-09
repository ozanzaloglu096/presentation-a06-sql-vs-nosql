// Equivalent MongoDB queries (run with: mongosh "mongodb://localhost:27017/catalogue" mongo-queries.js)

// 1. No JOIN needed: the category name is embedded in every product
db.products.find({}, { name: 1, "category.name": 1, price: 1 }).sort({ price: -1 });

// 2. Average rating per product: unwind the embedded reviews array
db.products.aggregate([
  { $project: { name: 1, reviews: { $size: "$reviews" }, avgRating: { $avg: "$reviews.rating" } } },
  { $sort: { reviews: -1, name: 1 } }
]);

// 3. Statistics per category (same as GET /api/stats/categories)
db.products.aggregate([
  { $group: { _id: "$category._id", name: { $first: "$category.name" }, products: { $sum: 1 },
              avgPrice: { $avg: "$price" }, stock: { $sum: "$stock" } } },
  { $sort: { name: 1 } }
]);

// 4. Array membership: products tagged 'office' (uses the multikey index on tags)
db.products.find({ tags: "office" }, { name: 1 }).sort({ name: 1 });

// 5. Flexible attributes: only products that have a "pages" attribute
db.products.find({ "attributes.pages": { $exists: true } }, { name: 1, "attributes.author": 1, "attributes.pages": 1 });

// 6. Atomic single-document update: decrement stock and add a review in ONE operation
db.products.updateOne({ _id: "p-003" }, { $inc: { stock: -1 }, $push: { reviews: { author: "demo-buyer", rating: 5, createdAt: new Date() } } });

// 7. Execution plan
db.products.find({ "category._id": "books" }).explain("queryPlanner").queryPlanner.winningPlan;

// Denormalisation cost: renaming a category must update every embedded copy
db.categories.updateOne({ _id: "books" }, { $set: { name: "Books & E-books" } });
db.products.updateMany({ "category._id": "books" }, { $set: { "category.name": "Books & E-books" } });
