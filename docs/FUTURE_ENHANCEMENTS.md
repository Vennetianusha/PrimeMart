# PrimeMart – Future Enhancements

The following capabilities are intentionally scoped out of V1 to keep the monolithic application clean, maintainable, and easy to run:

1. **QR-Based In-Store Access:** Printable aisle/shelf QR codes linking shoppers directly to product details and shelf-report forms.
2. **Payment Gateway Integration:** Replace the simulated backend payment processor with Razorpay or Stripe test-mode webhooks.
3. **Automated Reorder Alerts:** Scheduled email/SMS alerts when stock drops below `min_stock`.
4. **PDF Invoice Download:** Server-side invoice PDF generation using OpenPDF/iText.
5. **Barcode Scanner Integration:** USB/camera barcode lookup in the Staff POS New Sale screen.
6. **Multi-Store Support:** Branch-level inventory and store selector for hypermarket chains.
