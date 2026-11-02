/**
 * CRAACT TECHNOLOGIES - MAIN SCRIPT
 * Systems+ Inspired Redesign
 */

document.addEventListener('DOMContentLoaded', () => {
  // 1. Header scroll effect
  const header = document.querySelector('.site-header');
  window.addEventListener('scroll', () => {
    if (window.scrollY > 20) {
      header?.classList.add('scrolled');
    } else {
      header?.classList.remove('scrolled');
    }
  });

  // 2. Mobile Menu Toggle
  const mobileBtn = document.querySelector('.mobile-menu-btn');
  const mobileNav = document.querySelector('.mobile-nav-panel');

  if (mobileBtn && mobileNav) {
    mobileBtn.addEventListener('click', () => {
      mobileNav.classList.toggle('open');
      const isOpen = mobileNav.classList.contains('open');
      mobileBtn.setAttribute('aria-expanded', isOpen);
    });

    // Close mobile nav when clicking a link
    mobileNav.querySelectorAll('a').forEach(link => {
      link.addEventListener('click', () => {
        mobileNav.classList.remove('open');
      });
    });
  }

  // 3. Metric Counter Animation on Scroll Intersection
  const metricNumbers = document.querySelectorAll('.metric-number');
  let metricsAnimated = false;

  const animateMetrics = () => {
    metricNumbers.forEach(item => {
      const target = item.getAttribute('data-target');
      if (!target) return;

      // Handle numbers with symbols like 99.8%, 50+, 100+, 24/7
      const isPercentage = target.includes('%');
      const isPlus = target.includes('+');
      const isSlash = target.includes('/');

      if (isSlash) {
        // e.g. 24/7
        item.textContent = target;
        return;
      }

      const numericVal = parseFloat(target.replace(/[^0-9.]/g, ''));
      let current = 0;
      const duration = 1600;
      const stepTime = 20;
      const totalSteps = duration / stepTime;
      const stepIncrement = numericVal / totalSteps;

      const timer = setInterval(() => {
        current += stepIncrement;
        if (current >= numericVal) {
          clearInterval(timer);
          item.textContent = target;
        } else {
          item.textContent = (isPercentage ? current.toFixed(1) : Math.floor(current)) + (isPercentage ? '%' : isPlus ? '+' : '');
        }
      }, stepTime);
    });
  };

  const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
      if (entry.isIntersecting && !metricsAnimated) {
        metricsAnimated = true;
        animateMetrics();
      }
    });
  }, { threshold: 0.3 });

  const nutshellSec = document.querySelector('.nutshell-section');
  if (nutshellSec) {
    observer.observe(nutshellSec);
  }

  // 4. Industry Tab Filtering
  const industryTabs = document.querySelectorAll('.industry-tab-btn');
  const industryCards = document.querySelectorAll('.industry-card');

  if (industryTabs.length && industryCards.length) {
    industryTabs.forEach(tab => {
      tab.addEventListener('click', () => {
        industryTabs.forEach(t => t.classList.remove('active'));
        tab.classList.add('active');

        const filter = tab.getAttribute('data-filter');

        industryCards.forEach(card => {
          if (filter === 'all' || card.getAttribute('data-category') === filter) {
            card.style.display = 'flex';
          } else {
            card.style.display = 'none';
          }
        });
      });
    });
  }

  // 5. Consultation Modal Controls
  const modal = document.querySelector('.modal-overlay');
  const openModalBtns = document.querySelectorAll('.open-consultation-modal');
  const closeModalBtn = document.querySelector('.modal-close-btn');
  const consultForm = document.getElementById('consultationForm');
  const successMsg = document.querySelector('.form-success-message');

  const openModal = (e) => {
    if (e) e.preventDefault();
    modal?.classList.add('active');
    document.body.style.overflow = 'hidden';
  };

  const closeModal = () => {
    modal?.classList.remove('active');
    document.body.style.overflow = '';
  };

  openModalBtns.forEach(btn => btn.addEventListener('click', openModal));
  closeModalBtn?.addEventListener('click', closeModal);

  modal?.addEventListener('click', (e) => {
    if (e.target === modal) closeModal();
  });

  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && modal?.classList.contains('active')) {
      closeModal();
    }
  });

  // Form Submission
  if (consultForm) {
    consultForm.addEventListener('submit', (e) => {
      e.preventDefault();
      const submitBtn = consultForm.querySelector('.btn-form-submit');
      const originalText = submitBtn.textContent;
      submitBtn.textContent = 'Scheduling...';
      submitBtn.disabled = true;

      setTimeout(() => {
        consultForm.reset();
        submitBtn.textContent = originalText;
        submitBtn.disabled = false;
        if (successMsg) {
          successMsg.style.display = 'block';
          setTimeout(() => {
            closeModal();
            successMsg.style.display = 'none';
          }, 3000);
        }
      }, 900);
    });
  }
});
